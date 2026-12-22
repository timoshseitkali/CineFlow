package kz.cineflow.domain.entity;

import java.util.List;

public final class Movie extends Media {
    public Movie(int id, String title, String genre, int year, List<String> links) {
        super(id,title,genre,year,links);
        if (links.size()!=1) throw new IllegalArgumentException("Для фильма укажите одно видео.");
    }
    @Override public String format(){ return "Фильм"; }
}
