package kz.cineflow.application.usecase;

import java.util.*;
import kz.cineflow.application.dto.Card;
import kz.cineflow.domain.entity.*;
import kz.cineflow.domain.repository.*;

public final class CinemaService {
    private final Accounts accounts;
    private final Catalog catalog;
    private final Passwords passwords;
    private User user;

    public CinemaService(Accounts accounts,Catalog catalog,Passwords passwords) {
        this.accounts=accounts;
        this.catalog=catalog;
        this.passwords=passwords;
    }
    public User login(String name,char[] pass,boolean register) {
        user=null;
        name=name.strip().toLowerCase(Locale.ROOT);
        try {
            if (!name.matches("[\\p{L}0-9_.-]{3,40}") || pass.length<8)
                throw new IllegalArgumentException("Логин от 3 до 40 символов без пробелов, пароль от 8 символов.");
            if (register) accounts.register(name,passwords.encode(pass));
            var entry=accounts.find(name);
            if (entry==null || !passwords.matches(pass,entry.hash()))
                throw new IllegalArgumentException("Неверный логин или пароль.");
            return user=entry.user();
        } finally { Arrays.fill(pass,'\0'); }
    }
    public void logout(){ user=null; }
    private int id(){
        if(user==null) throw new IllegalStateException("Войдите в аккаунт.");
        return user.id();
    }
    private void requireAdmin(){
        id();
        if(!user.admin()) throw new SecurityException("Только для администратора.");
    }
    public List<Card> cards(){
        var states=catalog.activity(id());
        return catalog.all().stream().map(m->new Card(m,states.getOrDefault(m.id(),Activity.EMPTY))).toList();
    }
    public void save(Media media){ requireAdmin(); catalog.save(media); }
    public void delete(int title){ requireAdmin(); catalog.delete(title); }
    public void favorite(Card c){
        var a=c.state();
        catalog.update(id(),c.media().id(),new Activity(!a.favorite(),a.stars(),a.review(),a.watched(),a.episode()));
    }
    public void review(Card c,int stars,String text){
        var a=c.state();
        catalog.update(id(),c.media().id(),new Activity(a.favorite(),stars,text.strip(),a.watched(),a.episode()));
    }
    public void watched(Card c,int episode){
        var a=c.state();
        if(episode<1 || episode>c.media().sources().size()) throw new IllegalArgumentException("Нет такой серии.");
        catalog.update(id(),c.media().id(),new Activity(a.favorite(),a.stars(),a.review(),System.currentTimeMillis(),episode));
    }
    public List<Comment> comments(int title){ return catalog.comments(id(),title); }
    public void post(int title,int parent,String body,String spoiler){
        body=body.strip();
        spoiler=spoiler.strip();
        if((body.isEmpty() && spoiler.isEmpty()) || body.length()>1500 || spoiler.length()>1500)
            throw new IllegalArgumentException("Заполните хотя бы одно поле. До 1500 символов в каждом.");
        catalog.post(id(),title,parent,body,spoiler);
    }
    public void vote(Comment message){catalog.vote(id(),message.id(),!message.supported());}
}
