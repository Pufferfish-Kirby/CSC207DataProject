package entity;

import java.time.LocalDate;

/**
 * One row of the daily artist chart: where an artist ranked on one chart on one day.
 *
 * @param date the day of the chart
 * @param chart which chart this row belongs to
 * @param rank the artist's rank that day
 * @param uri the artist's Spotify URI
 * @param peakRank the best rank the artist has reached on this chart so far
 * @param peakDate the date of that peak, or null if unknown
 * @param daysOnChart total days the artist has been on this chart so far
 */
public record ChartEntry(
        LocalDate date,
        Chart chart,
        int rank,
        String uri,
        int peakRank,
        LocalDate peakDate,
        int daysOnChart) {}