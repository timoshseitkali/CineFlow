package kz.cineflow.application.usecase;

public interface Passwords {
    String encode(char[] password);
    boolean matches(char[] password,String encoded);
}
