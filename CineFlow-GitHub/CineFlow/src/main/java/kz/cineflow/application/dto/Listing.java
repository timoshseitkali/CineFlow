package kz.cineflow.application.dto;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import kz.cineflow.domain.entity.*;

public record Listing(int number, String title,int year,String genre,String wiki,String country,
                      String creator,String description,String video,String section){
    public static final List<Listing> ALL=read();
    private static List<Listing> read(){
        List<Listing> rows=new ArrayList<>();
        try(var in=new BufferedReader(new InputStreamReader(Listing.class.getResourceAsStream("/catalog.txt"),StandardCharsets.UTF_8))){
            for(String row:in.lines().toList()){
                String[] v=row.split("[|]");
                rows.add(new Listing(rows.size()+1,v[0],Integer.parseInt(v[1]),v[2],v[3],v[4],v[5],v[6],v[7],v[8]));
            }
        }catch(IOException e){throw new UncheckedIOException(e);}
        return List.copyOf(rows);
    }
    public String url(){return "https://www.youtube.com/watch?v="+video;}
    public Media media(){return Media.create(0,title,genre,year,section.equals("Сериалы"),List.of(url()));}
    public static Listing of(Media m){
        return ALL.stream().filter(r->r.url().equals(m.sources().getFirst())).findFirst().orElse(null);
    }
    public static String type(Media m){
        var r=of(m);
        return r!=null?r.section():m instanceof Series?"Сериалы":"Фильмы";
    }
}
