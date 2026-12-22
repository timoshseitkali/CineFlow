package kz.cineflow.domain.repository;

import java.util.List;
import kz.cineflow.domain.entity.Comment;

public interface Discussion {
    List<Comment> comments(int user,int title);
    void post(int user,int title,int parent,String body,String spoiler);
    void vote(int user,int comment,boolean support);
}
