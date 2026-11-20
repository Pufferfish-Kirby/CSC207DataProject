package use_case.compare_songs;

/** Two title queries, a chart market, and optional selections made after a title collision. */
public record CompareSongsInputData(
    String firstTitle,
    String secondTitle,
    String country,
    String firstSelection,
    String secondSelection) {}
