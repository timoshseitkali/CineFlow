import java.sql.DriverManager;
import kz.cineflow.infrastructure.datasource.DatabaseSetup;
import kz.cineflow.infrastructure.repository.JdbcRepository;
import kz.cineflow.application.usecase.CinemaService;
import kz.cineflow.infrastructure.Pbkdf2;

public class CheckJdbcLogin {
    private static void check(boolean value) {
        if (!value) throw new AssertionError();
    }
    public static void main(String[] args) throws Exception {
        String url="jdbc:h2:mem:cineflow_login;MODE=MySQL";
        try(var keeper=DriverManager.getConnection(url)){
            DatabaseSetup.initialize(keeper);
            var repo=new JdbcRepository(()->DriverManager.getConnection(url));
            var service=new CinemaService(repo,repo,new Pbkdf2());
            String login="student";
            char[] pass="test-only-123".toCharArray();
            service.login(login,pass.clone(),true);
            int id=repo.find(login).user().id();
            service.logout();
            check(repo.find("unknown")==null);
            try {
                service.login(login,"wrong-password".toCharArray(),false);
                throw new AssertionError();
            } catch(IllegalArgumentException expected) { }
            check(service.login(login,pass.clone(),false).id()==id);
            var cards=service.cards();
            check(cards.size()==27);
            var card=cards.getFirst();
            service.favorite(card);
            check(service.cards().getFirst().state().favorite());
            service.post(card.media().id(),0,"Test","Hidden");
            var msg=service.comments(card.media().id()).getLast();
            check(msg.author().equals(login));
            service.vote(msg);
            check(service.comments(card.media().id()).getLast().supported());
            service.logout();
            DatabaseSetup.initialize(keeper);
            check(service.login(login,pass.clone(),false).id()==id);
            check(service.cards().getFirst().state().favorite());
            System.out.println("JDBC OK: register, login, invalid credentials, catalog, favorite, comment, vote, restart");
        }
    }
}
