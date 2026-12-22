package kz.cineflow.infrastructure.datasource;

import java.sql.*;
import java.util.*;
import kz.cineflow.infrastructure.repository.DemoRepository;
import kz.cineflow.domain.entity.*;

public final class DatabaseSetup {
    private DatabaseSetup(){}
    private static final String SCHEMA = """

CREATE TABLE IF NOT EXISTS cf_users (
 id INT AUTO_INCREMENT PRIMARY KEY,
 login VARCHAR(40) UNIQUE NOT NULL,
 secret VARCHAR(180) NOT NULL,
 admin_flag BOOLEAN NOT NULL DEFAULT FALSE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS cf_titles (
 id INT AUTO_INCREMENT PRIMARY KEY,
 title VARCHAR(120) NOT NULL,
 genre VARCHAR(60) NOT NULL,
 release_year INT NOT NULL,
 series BOOLEAN NOT NULL,
 UNIQUE(title, release_year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS cf_episodes (
 title_id INT NOT NULL,
 episode_no INT NOT NULL,
 source VARCHAR(1500) NOT NULL,
 PRIMARY KEY(title_id,episode_no),
 FOREIGN KEY(title_id) REFERENCES cf_titles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS cf_activity (
 user_id INT NOT NULL,
 title_id INT NOT NULL,
 favorite BOOLEAN NOT NULL DEFAULT FALSE,
 stars INT DEFAULT 0,
 review VARCHAR(500) DEFAULT '',
 watched_at BIGINT DEFAULT 0,
 last_episode INT DEFAULT 0,
 PRIMARY KEY(user_id,title_id),
 FOREIGN KEY(user_id) REFERENCES cf_users(id) ON DELETE CASCADE,
 FOREIGN KEY(title_id) REFERENCES cf_titles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS cf_comments (
 id INT AUTO_INCREMENT PRIMARY KEY,
 title_id INT NOT NULL,
 user_id INT NOT NULL,
 parent_id INT NULL,
 body VARCHAR(1500) NOT NULL,
 spoiler VARCHAR(1500) NOT NULL,
 posted BIGINT NOT NULL,
 FOREIGN KEY(title_id) REFERENCES cf_titles(id) ON DELETE CASCADE,
 FOREIGN KEY(user_id) REFERENCES cf_users(id) ON DELETE CASCADE,
 FOREIGN KEY(parent_id) REFERENCES cf_comments(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS cf_votes (
 comment_id INT NOT NULL,
 user_id INT NOT NULL,
 PRIMARY KEY(comment_id,user_id),
 FOREIGN KEY(comment_id) REFERENCES cf_comments(id) ON DELETE CASCADE,
 FOREIGN KEY(user_id) REFERENCES cf_users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
""";
    public static void initialize(Connection db) throws SQLException {
        if(!db.getAutoCommit()) throw new SQLException("Требуется отдельное соединение для настройки.");
        try(var s=db.createStatement()){
            for(String ddl:SCHEMA.split(";"))if(!ddl.isBlank())s.executeUpdate(ddl.strip());
        }
        db.setAutoCommit(false);
        try {
            if(!installed(db)) seed(db);
            else {
                upgradeComments(db);
                addDiscussions(db);
            }
            db.commit();
        } catch(SQLException|RuntimeException ex){
            db.rollback();
            throw ex;
        } finally {db.setAutoCommit(true);}
    }

    // Служебный логин недоступен через форму регистрации. Метка сохраняется вместе с данными.
    private static void upgradeComments(Connection db) throws SQLException {
        String suffix=" · демо";
        Map<String,Integer> oldUsers=new HashMap<>();
        try(var s=db.prepareStatement("SELECT id,login FROM cf_users WHERE secret=? AND login LIKE ?")){
            s.setString(1,"!disabled");
            s.setString(2,"@%"+suffix);
            try(var rows=s.executeQuery()){
                while(rows.next()){
                    String login=rows.getString(2);
                    if(login.endsWith(suffix))oldUsers.put(login.substring(0,login.length()-suffix.length()),rows.getInt(1));
                }
            }
        }
        if(oldUsers.isEmpty())return;
        var sample=new DemoRepository();
        var authors=new HashSet<String>();
        try(var dates=db.prepareStatement("UPDATE cf_comments SET posted=? WHERE user_id=? AND body=? AND spoiler=?");
            var names=db.prepareStatement("UPDATE cf_users SET login=? WHERE id=? AND login=? AND secret='!disabled'")){
            for(Media title:sample.all()){
                for(Comment msg:sample.comments(0,title.id())){
                    Integer uid=oldUsers.get(msg.author());
                    if(uid==null)continue;
                    dates.setLong(1,msg.posted());
                    dates.setInt(2,uid);
                    dates.setString(3,msg.body());
                    dates.setString(4,msg.spoiler());
                    dates.addBatch();
                    if(authors.add(msg.author())){
                        names.setString(1,msg.author());
                        names.setInt(2,uid);
                        names.setString(3,msg.author()+suffix);
                        names.addBatch();
                    }
                }
            }
            if(!authors.isEmpty()){
                dates.executeBatch();
                names.executeBatch();
            }
        }
    }

    private static void addDiscussions(Connection db) throws SQLException {
        try(var s=db.createStatement();var r=s.executeQuery("SELECT id FROM cf_users WHERE login='@cineflow-discussions-v2'")){
            if(r.next())return;
        }
        insert(db,"INSERT INTO cf_users(login,secret) VALUES(?,'!disabled')","@cineflow-discussions-v2");
        var sample=new DemoRepository();
        String sql="""
            INSERT INTO cf_comments(title_id,user_id,body,spoiler,posted)
            SELECT t.id,u.id,?,'',? FROM cf_titles t CROSS JOIN cf_users u
            WHERE t.title=? AND t.release_year=? AND u.login=? AND u.secret='!disabled'
            """;
        try(var p=db.prepareStatement(sql)){
            for(Media title:sample.all()){
                for(Comment msg:sample.comments(0,title.id()).stream().skip(5).toList()){
                    p.setString(1,msg.body());
                    p.setLong(2,msg.posted());
                    p.setString(3,title.title());
                    p.setInt(4,title.year());
                    p.setString(5,msg.author());
                    p.addBatch();
                }
            }
            p.executeBatch();
        }
    }

    private static boolean installed(Connection db)throws SQLException{
        try(var s=db.createStatement();var r=s.executeQuery("SELECT id FROM cf_users WHERE login='@cineflow-v1'")){
            return r.next();
        }
    }
    private static int insert(Connection db,String sql,Object... args)throws SQLException{
        try(var p=db.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
            for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);
            p.executeUpdate();
            try(var keys=p.getGeneratedKeys()){
                if(!keys.next())throw new SQLException("Не получен ID записи.");
                return keys.getInt(1);
            }
        }
    }
    private static void seed(Connection db)throws SQLException{
        var sample=new DemoRepository();
        String account="INSERT INTO cf_users(login,secret) VALUES(?,'!disabled')";
        insert(db,account,"@cineflow-v1");
        insert(db,account,"@cineflow-discussions-v2");
        var authors=new HashMap<String,Integer>();
        var titles=new HashMap<String,Integer>();
        try(var s=db.createStatement();var r=s.executeQuery("SELECT id,title,release_year FROM cf_titles")){
            while(r.next())titles.put(r.getString(2)+"|"+r.getInt(3),r.getInt(1));
        }
        String post="INSERT INTO cf_comments(title_id,user_id,parent_id,body,spoiler,posted) VALUES(?,?,?,?,?,?)";
        try(var videos=db.prepareStatement("INSERT INTO cf_episodes(title_id,episode_no,source) VALUES(?,?,?)");
            var replies=db.prepareStatement(post)){
            for(Media m:sample.all()){
                Integer id=titles.get(m.title()+"|"+m.year());
                if(id==null){
                    id=insert(db,"INSERT INTO cf_titles(title,genre,release_year,series) VALUES(?,?,?,?)",
                            m.title(),m.genre(),m.year(),m instanceof Series);
                    int n=0;
                    for(String src:m.sources()){
                        videos.setInt(1,id);videos.setInt(2,++n);videos.setString(3,src);videos.addBatch();
                    }
                }
                var messages=sample.comments(0,m.id());
                var parents=new HashSet<Integer>();
                for(Comment msg:messages)parents.add(msg.parent());
                var ids=new HashMap<Integer,Integer>();
                for(Comment msg:messages){
                    if(!authors.containsKey(msg.author()))authors.put(msg.author(),insert(db,account,msg.author()));
                    Integer parent=ids.get(msg.parent());
                    int uid=authors.get(msg.author());
                    if(parents.contains(msg.id())){
                        ids.put(msg.id(),insert(db,post,id,uid,parent,msg.body(),msg.spoiler(),msg.posted()));
                    }else{
                        replies.setInt(1,id);replies.setInt(2,uid);replies.setObject(3,parent);
                        replies.setString(4,msg.body());replies.setString(5,msg.spoiler());
                        replies.setLong(6,msg.posted());replies.addBatch();
                    }
                }
            }
            videos.executeBatch();
            replies.executeBatch();
        }
    }
}
