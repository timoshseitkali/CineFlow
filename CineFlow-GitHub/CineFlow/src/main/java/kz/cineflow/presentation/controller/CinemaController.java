package kz.cineflow.presentation.controller;

import java.util.List;
import java.util.Comparator;
import java.awt.Desktop;
import java.io.*;
import java.net.URI;
import kz.cineflow.application.dto.Card;
import kz.cineflow.application.usecase.CinemaService;
import kz.cineflow.domain.entity.*;

public final class CinemaController {
    private final CinemaService service;
    public CinemaController(CinemaService service){ this.service=service; }
    public User login(String name,char[] pass,boolean create){ return service.login(name,pass,create); }
    public void logout(){ service.logout(); }
    public List<Card> cards(){ return service.cards(); }
    public void favorite(Card card){ service.favorite(card); }
    public void review(Card card,int score,String text){ service.review(card,score,text); }
    public void delete(Card card){ service.delete(card.media().id()); }
    public void save(int id,String title,String genre,String year,boolean series,String sources){
        int y;
        try { y=Integer.parseInt(year.strip()); }
        catch(NumberFormatException ex){ throw new IllegalArgumentException("Год должен быть числом."); }
        var links=sources.lines().map(String::strip).filter(s->!s.isEmpty()).toList();
        service.save(Media.create(id,title,genre,y,series,links));
    }
    public void watched(Card card,int episode){ service.watched(card,episode); }

    public List<Card> filter(List<Card> cards,int mode,String genre,String search){
        return cards.stream()
            .filter(c->mode==0 || (mode==1?c.state().favorite():c.state().watched()>0))
            .filter(c->genre==null || c.media().genre().equals(genre))
            .filter(c->c.media().title().toLowerCase().contains(search.strip().toLowerCase()))
            .sorted(mode==2?Comparator.comparingLong((Card c)->c.state().watched()).reversed():Comparator.comparingInt(c->c.media().id()))
            .toList();
    }
    public List<Comment> comments(int title){return service.comments(title);}
    public void post(int title,int parent,String text,String spoiler){service.post(title,parent,text,spoiler);}
    public void vote(Comment c){service.vote(c);}
}
