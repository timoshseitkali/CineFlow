import kz.cineflow.application.usecase.CinemaService;
import kz.cineflow.infrastructure.Pbkdf2;
import kz.cineflow.infrastructure.repository.DemoRepository;
import kz.cineflow.presentation.controller.CinemaController;

public class CheckCinema {
    static int n;
    static void check(boolean ok){
        if(!ok) throw new AssertionError("Check "+(n+1));
        n++;
    }
    static void rejected(Runnable action){
        try { action.run(); throw new AssertionError("Expected rejection"); }
        catch (SecurityException | IllegalArgumentException | IllegalStateException expected){ n++; }
    }
    public static void main(String[] args){
        var repo=new DemoRepository();
        var service=new CinemaService(repo,repo,new Pbkdf2());
        var c=new CinemaController(service);
        rejected(c::cards);
        check(c.login("temirlan","demo-pass".toCharArray(),true).admin());
        check(c.cards().size()==27);
        for(var card:c.cards()){var list=c.comments(card.media().id());check(list.size()==9);check(list.stream().anyMatch(m->!m.spoiler().isBlank()));check(list.stream().anyMatch(m->m.parent()>0));}
        check(c.filter(c.cards(),0,"Космос","ОРБ").size()==1);
        c.save(0,"Путь","Драма","2025",false,"media/clip1.mp4");
        check(c.cards().size()==28);
        var id=c.cards().getLast().media().id();
        c.save(id,"Путь 2","Драма","2026",true,"media/clip1.mp4\nmedia/clip3.mp4");
        check(c.cards().getLast().media().sources().size()==2);
        rejected(()->c.save(0,"X","Y","2020",false,"file:///x"));
        rejected(()->c.save(0,"X","Y","2020",false,"media/clip1.mp4\nmedia/clip2.mp4"));
        c.favorite(c.cards().getLast());
        check(c.filter(c.cards(),1,null,"").size()==1);
        c.review(c.cards().getLast(),5,"Супер");
        service.watched(c.cards().getLast(),2);
        var a=c.filter(c.cards(),2,null,"").getFirst().state();
        check(a.episode()==2 && a.favorite() && a.stars()==5 && a.review().equals("Супер"));
        rejected(()->service.watched(c.cards().getLast(),3));
        rejected(()->c.review(c.cards().getLast(),6,""));
        c.logout();
        rejected(()->c.login("temirlan","wrong-pass".toCharArray(),false));
        check(!c.login("viewer","test-pass".toCharArray(),true).admin());
        check(!c.cards().getLast().state().favorite());
        rejected(()->c.delete(c.cards().getLast()));
        rejected(()->c.save(0,"X","Y","2020",false,"media/clip1.mp4"));
        c.logout();
        c.login("temirlan","demo-pass".toCharArray(),false);
        c.delete(c.cards().getLast());
        check(c.cards().size()==27 && repo.activity(1).isEmpty());
        c.post(2,0,"Мнение","Концовка");
        var first=c.comments(2).getLast();
        check(first.spoiler().equals("Концовка") && first.body().equals("Мнение"));
        rejected(()->c.post(2,0," "," "));
        rejected(()->c.post(2,0,"X".repeat(1501),""));
        rejected(()->c.post(3,first.id(),"Не та карточка",""));
        c.vote(first);
        c.vote(first);
        check(c.comments(2).getLast().votes()==1);
        c.logout();
        rejected(()->c.comments(2));
        c.login("viewer","test-pass".toCharArray(),false);
        check(!c.comments(2).getLast().supported());
        c.vote(c.comments(2).getLast());
        check(c.comments(2).getLast().votes()==2);
        c.vote(c.comments(2).getLast());
        check(c.comments(2).getLast().votes()==1);
        c.post(2,first.id(),"","Мой ответ");
        check(c.comments(2).getLast().parent()==first.id() && c.comments(2).getLast().author().equals("viewer"));
        check(c.comments(3).size()==9);
        check(kz.cineflow.application.dto.Listing.ALL.stream().map(row->row.url()).distinct().count()==24);
        System.out.println("OK: "+n);
    }
}
