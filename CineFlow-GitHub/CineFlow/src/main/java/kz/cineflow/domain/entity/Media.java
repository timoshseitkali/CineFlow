package kz.cineflow.domain.entity;

import java.util.List;
import java.net.URI;

public abstract sealed class Media permits Movie, Series {
    private final int id, year;
    private final String title, genre;
    private final List<String> sources;

    protected Media(int id, String title, String genre, int year, List<String> sources) {
        this.id = id;
        this.title = title.strip();
        this.genre = genre.strip();
        this.year = year;
        this.sources = List.copyOf(sources);
        if (this.title.isEmpty() || this.title.length()>120 || this.genre.isEmpty()
                || this.genre.length()>60 || year<1888 || year>2100 || sources.isEmpty())
            throw new IllegalArgumentException("Проверьте название, жанр, год (1888–2100) и список видео.");
        for (String s : sources) {
            boolean demo = s.matches("media/clip[1-3]\\.mp4");
            if (s.length()>1500 || !(demo || (s.startsWith("https://") && URI.create(s).getHost()!=null)))
                throw new IllegalArgumentException("Укажите HTTPS-ссылку или путь к демонстрационному ролику.");
        }
    }
    public static Media create(int id, String name, String genre, int year, boolean series, List<String> links) {
        return series ? new Series(id,name,genre,year,links) : new Movie(id,name,genre,year,links);
    }
    public abstract String format();
    public int id(){ return id; }
    public int year(){ return year; }
    public String title(){ return title; }
    public String genre(){ return genre; }
    public List<String> sources(){ return sources; }
}
