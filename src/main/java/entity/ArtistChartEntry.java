package entity;

import java.time.LocalDate;

/**
 * An artist's rank and historical chart totals as reported on one day.
 *
 * @param date the day of the chart
 * @param chart the chart market
 * @param rank the artist's rank that day
 * @param uri the artist's Spotify URI
 * @param peakRank the best rank the artist has reached on this chart
 * @param peakDate the date of the peak, if known
 * @param daysOnChart total days the artist has been on this chart
 */
public record ArtistChartEntry(
    LocalDate date,
    Chart chart,
    int rank,
    String uri,
    int peakRank,
    LocalDate peakDate,
    int daysOnChart) {}
