package use_case.view_artist_profile;

import java.time.LocalDate;

/**
 * An artist's stats on one chart.
 *
 * @param chartName the chart's display name
 * @param bestRank best rank in the chart window
 * @param bestRankDate earliest date that best rank was reached
 * @param daysCharted number of days charted in the window
 * @param averageRank average rank over those days
 * @param peakRank best rank since the artist's first entry on this chart
 * @param totalDaysOnChart total days on this chart since the first entry
 * @param sinceChartBegan true when the total equals every day since the chart began
 */
public record ChartStats(
    String chartName,
    int bestRank,
    LocalDate bestRankDate,
    int daysCharted,
    double averageRank,
    int peakRank,
    int totalDaysOnChart,
    boolean sinceChartBegan) {}
