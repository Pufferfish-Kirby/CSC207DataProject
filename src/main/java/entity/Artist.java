package entity;

/**
 * An artist and their current Spotify listener numbers.
 *
 * @param uri the artist's unique Spotify URI
 * @param name the artist's name
 * @param monthlyListeners current monthly listeners, or null if unknown
 * @param monthlyListenersRank current listener ranking, or null if unknown
 */
public record Artist(
    String uri, String name, Long monthlyListeners, Integer monthlyListenersRank) {}
