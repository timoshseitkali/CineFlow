package kz.cineflow.domain.entity;

public record Activity(boolean favorite, int stars, String review, long watched, int episode) {
    public static final Activity EMPTY = new Activity(false,0,"",0,0);
    public Activity {
        if (stars<0 || stars>5 || review.length()>500)
            throw new IllegalArgumentException("Оценка до 5, отзыв до 500 символов.");
    }
}
