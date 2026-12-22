package kz.cineflow.domain.entity;

import java.util.List;

public final class Series extends Media {
    public Series(int id, String title, String genre, int year, List<String> links) {
        super(id,title,genre,year,links);
        
    }
    @Override public String format(){ return "Сериал • серий: " + sources().size(); }
}
