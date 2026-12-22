package kz.cineflow.domain.repository;

import kz.cineflow.domain.entity.User;

public interface Accounts {
    record Entry(User user, String hash) {}
    void register(String login,String hash);
    Entry find(String login);
}
