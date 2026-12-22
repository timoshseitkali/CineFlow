package kz.cineflow.domain.entity;

public record Comment(int id,int title,int parent,String author,String body,String spoiler,
                      long posted,int votes,boolean supported) {}
