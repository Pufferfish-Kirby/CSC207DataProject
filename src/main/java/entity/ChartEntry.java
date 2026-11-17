package entity;

import java.time.LocalDate;

/**
 * One song's position on one country's chart on one day.
 *
 * @param date the chart date
 * @param country the chart's country
 * @param rank the rank on that day (1 is best)
 * @param streams the stream count, or null if unknown
 * @param peakRank the best rank the song has ever reached
 * @param peakDate the date the peak rank was reached
 * @param daysOnChart the total days the song has been on the chart
 * @param consecutiveDays the current unbroken run of days on the chart
 * @param entryStatus the chart movement label, for example {@code NEW_ENTRY}
 */
public record ChartEntry(
    LocalDate date,
    Country country,
    int rank,
    Long streams,
    int peakRank,
    LocalDate peakDate,
    int daysOnChart,
    int consecutiveDays,
    String entryStatus) {}
