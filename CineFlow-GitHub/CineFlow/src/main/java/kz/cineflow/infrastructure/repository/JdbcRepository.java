package kz.cineflow.infrastructure.repository;

import java.sql.*;
import java.util.*;
import kz.cineflow.domain.entity.*;
import kz.cineflow.domain.repository.*;
import kz.cineflow.infrastructure.datasource.DBconnection;

public final class JdbcRepository implements Accounts,Catalog {
    @FunctionalInterface
    public interface Connections { Connection open() throws SQLException; }
    private final Connections connections;
    public JdbcRepository(){ this(DBconnection::getConnection); }
    public JdbcRepository(Connections connections){ this.connections=Objects.requireNonNull(connections); }

    private interface Job<T>{ T run(Connection c) throws SQLException; }
    private <T> T transaction(Job<T> job){
        try(Connection c=connections.open()){
            c.setAutoCommit(false);
            try {
                T value=job.run(c);
                c.commit();
                return value;
            } catch(SQLException | RuntimeException e){ c.rollback(); throw e; }
        } catch(SQLException e){
            String message=switch(e.getErrorCode()){
                case 1062 -> "Такой логин или название с этим годом уже существует.";
                case 1146 -> "Запустите настройку FreeDB через Main.";
                case 1045,1044 -> "Проверьте пользователя и пароль FreeDB.";
                default -> "Ошибка JDBC ("+e.getSQLState()+"): "+e.getMessage();
            };
            throw new IllegalStateException(message,e);
        }
    }
    private PreparedStatement query(Connection c,String sql,Object... args) throws SQLException {
        var p=c.prepareStatement(sql);
        for(int i=0;i<args.length;i++) p.setObject(i+1,args[i]);
        return p;
    }
    private void execute(Connection c,String sql,Object... args) throws SQLException {
        try(var p=query(c,sql,args)){ p.executeUpdate(); }
    }
    public void register(String login,String hash){
        transaction(c->{execute(c,"INSERT INTO cf_users(login,secret) VALUES(?,?)",login,hash);return null;});
    }
    public Entry find(String login){
        return transaction(c->{
            try(var p=query(c,"SELECT * FROM cf_users WHERE login=?",login);var r=p.executeQuery()){
                if(!r.next()) return null;
                return new Entry(new User(r.getInt("id"),r.getString("login"),r.getBoolean("admin_flag")),r.getString("secret"));
            }
        });
    }
    public List<Media> all(){
        return transaction(c->{
            Map<Integer,List<String>> links=new HashMap<>();
            try(var p=query(c,"SELECT * FROM cf_episodes ORDER BY title_id,episode_no");var r=p.executeQuery()){
                while(r.next()) links.computeIfAbsent(r.getInt(1),k->new ArrayList<>()).add(r.getString(3));
            }
            List<Media> items=new ArrayList<>();
            try(var p=query(c,"SELECT * FROM cf_titles ORDER BY id");var r=p.executeQuery()){
                while(r.next()){
                    int id=r.getInt("id");
                    items.add(Media.create(id,r.getString("title"),r.getString("genre"),r.getInt("release_year"),
                            r.getBoolean("series"),links.getOrDefault(id,List.of())));
                }
            }
            return items;
        });
    }
    public void save(Media m){
        transaction(c->{
            int id=m.id();
            if(id==0){
                execute(c,"INSERT INTO cf_titles(title,genre,release_year,series) VALUES(?,?,?,?)",
                    m.title(),m.genre(),m.year(),m instanceof Series);
                try(var p=query(c,"SELECT LAST_INSERT_ID()");var r=p.executeQuery()){r.next(); id=r.getInt(1);}
            } else {
                execute(c,"UPDATE cf_titles SET title=?,genre=?,release_year=?,series=? WHERE id=?",
                    m.title(),m.genre(),m.year(),m instanceof Series,id);
                execute(c,"DELETE FROM cf_episodes WHERE title_id=?",id);
                execute(c,"UPDATE cf_activity SET last_episode=0,watched_at=0 WHERE title_id=? AND last_episode>?",id,m.sources().size());
            }
            int n=0;
            for(String source:m.sources())
                execute(c,"INSERT INTO cf_episodes(title_id,episode_no,source) VALUES(?,?,?)",id,++n,source);
            return null;
        });
    }
    public void delete(int id){
        transaction(c->{execute(c,"DELETE FROM cf_titles WHERE id=?",id);return null;});
    }
    public Map<Integer,Activity> activity(int user){
        return transaction(c->{
            Map<Integer,Activity> result=new HashMap<>();
            try(var p=query(c,"SELECT * FROM cf_activity WHERE user_id=?",user);var r=p.executeQuery()){
                while(r.next()) result.put(r.getInt("title_id"),new Activity(r.getBoolean("favorite"),r.getInt("stars"),
                    r.getString("review"),r.getLong("watched_at"),r.getInt("last_episode")));
            }
            return result;
        });
    }
    public void update(int user,int title,Activity a){
        transaction(c->{
            execute(c,"""
                INSERT INTO cf_activity(user_id,title_id,favorite,stars,review,watched_at,last_episode)
                VALUES(?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE favorite=?,stars=?,review=?,watched_at=?,last_episode=?
                """,user,title,a.favorite(),a.stars(),a.review(),a.watched(),a.episode(),
                a.favorite(),a.stars(),a.review(),a.watched(),a.episode());
            return null;
        });
    }
    public List<Comment> comments(int user,int title){
        return transaction(c->{
            List<Comment> list=new ArrayList<>();
            try(var p=query(c,"""
                    SELECT m.*,u.login,
                      (SELECT COUNT(*) FROM cf_votes v WHERE v.comment_id=m.id) AS likes,
                      EXISTS(SELECT 1 FROM cf_votes v WHERE v.comment_id=m.id AND v.user_id=?) AS mine
                    FROM cf_comments m JOIN cf_users u ON u.id=m.user_id
                    WHERE m.title_id=? ORDER BY m.id
                    """,user,title);var r=p.executeQuery()){
                while(r.next())list.add(new Comment(r.getInt("id"),title,r.getInt("parent_id"),r.getString("login"),
                    r.getString("body"),r.getString("spoiler"),r.getLong("posted"),r.getInt("likes"),r.getBoolean("mine")));
            }
            return list;
        });
    }
    public void post(int user,int title,int parent,String body,String spoiler){
        transaction(c->{
            if(parent!=0){
                try(var p=query(c,"SELECT id FROM cf_comments WHERE id=? AND title_id=?",parent,title);var r=p.executeQuery()){
                    if(!r.next())throw new IllegalArgumentException("Обсуждение не найдено.");
                }
            }
            execute(c,"INSERT INTO cf_comments(title_id,user_id,parent_id,body,spoiler,posted) VALUES(?,?,?,?,?,?)",
                title,user,parent==0?null:parent,body,spoiler,System.currentTimeMillis());
            return null;
        });
    }
    public void vote(int user,int comment,boolean support){
        transaction(c->{
            execute(c,support?"INSERT IGNORE INTO cf_votes(user_id,comment_id) VALUES(?,?)":
                "DELETE FROM cf_votes WHERE user_id=? AND comment_id=?",user,comment);
            return null;
        });
    }
}
