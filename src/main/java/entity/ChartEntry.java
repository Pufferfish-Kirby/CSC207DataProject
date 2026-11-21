package entity;

import java.time.LocalDate;

/** A track's daily rank and the historical chart totals reported on that date. */
public record ChartEntry(
    LocalDate date,
    String country,
    int rank,
    long streams,
    int peakRank,
    LocalDate peakDate,
    int daysOnChart,
    int consecutiveDays,
    String entryStatus) {}
