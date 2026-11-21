package entity;

import java.time.LocalDate;

/** A Spotify track with a canonical identifier shared by its release variants. */
public record Song(String uri, String title, String artistNames, LocalDate releaseDate) {}
