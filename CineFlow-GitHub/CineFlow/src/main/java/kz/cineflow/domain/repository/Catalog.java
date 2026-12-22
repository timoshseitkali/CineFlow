package kz.cineflow.domain.repository;

import java.util.*;
import kz.cineflow.domain.entity.*;

public interface Catalog extends Discussion {
    List<Media> all();
    void save(Media item);
    void delete(int id);
    Map<Integer,Activity> activity(int user);
    void update(int user, int title, Activity activity);
}
