import java.sql.*;
import kz.cineflow.infrastructure.datasource.DatabaseSetup;

public class CheckSetup {
    static int count(Connection db,String table)throws Exception{
        try(var s=db.createStatement();var r=s.executeQuery("SELECT COUNT(*) FROM "+table)){
            r.next();return r.getInt(1);
        }
    }
    public static void main(String[] args)throws Exception{
        try(var db=DriverManager.getConnection("jdbc:h2:mem:test;MODE=MySQL");var s=db.createStatement()){
            DatabaseSetup.initialize(db);
            DatabaseSetup.initialize(db);
            if(count(db,"cf_titles")!=27 || count(db,"cf_episodes")!=28 || count(db,"cf_comments")!=243
                || count(db,"cf_comments WHERE parent_id IS NOT NULL")!=27
                || count(db,"cf_comments WHERE spoiler<>''")!=27)throw new AssertionError();
            s.executeUpdate("INSERT INTO cf_users(login,secret) VALUES('student','test')");
            s.executeUpdate("DELETE FROM cf_users WHERE login='@cineflow-discussions-v2'");
            try(var remove=db.prepareStatement("DELETE FROM cf_comments WHERE body=?")){
                var old=new kz.cineflow.infrastructure.repository.DemoRepository();
                for(var m:old.all())for(var comment:old.comments(0,m.id()).stream().skip(5).toList()){
                    remove.setString(1,comment.body());remove.executeUpdate();
                }
            }
            if(count(db,"cf_comments")!=135)throw new AssertionError();
            s.executeUpdate("UPDATE cf_users SET login=CONCAT(login,' · демо') WHERE login LIKE '@%' AND login NOT LIKE '@cineflow-%'");
            s.executeUpdate("UPDATE cf_comments SET posted=1");
            s.executeUpdate("INSERT INTO cf_comments(user_id,title_id,body,spoiler,posted) SELECT u.id,t.id,'test','',12345 FROM cf_users u,cf_titles t WHERE u.login='student' AND t.title='Дюна'");
            s.executeUpdate("INSERT INTO cf_votes(user_id,comment_id) SELECT id,1 FROM cf_users WHERE login='student'");
            for(int i=0;i<2;i++){
                DatabaseSetup.initialize(db);
                if(count(db,"cf_users WHERE login LIKE '%демо'")!=0 ||
                    count(db,"cf_comments WHERE posted=12345")!=1 ||
                    count(db,"cf_comments WHERE posted=1")!=0 ||
                    count(db,"cf_votes")!=1 ||
                    count(db,"cf_comments c JOIN cf_comments p ON c.parent_id=p.id WHERE c.posted<=p.posted")!=0)
                    throw new AssertionError();
                try(var times=s.executeQuery("SELECT COUNT(DISTINCT posted) FROM cf_comments")){
                    times.next();
                    if(times.getInt(1)!=244)throw new AssertionError();
                }
            }
            System.out.println("Migration OK: 243 distinct dates, users, votes and reply order preserved");
            s.executeUpdate("DELETE FROM cf_titles WHERE title='Дюна'");
            DatabaseSetup.initialize(db);
            if(count(db,"cf_titles")!=26 || count(db,"cf_comments")!=234 ||
               count(db,"cf_users WHERE login='student'")!=1)throw new AssertionError();
            System.out.println("Setup OK: 27 titles, 28 videos, 243 comments. Repeated start and cascade OK.");
        }
    }
}
