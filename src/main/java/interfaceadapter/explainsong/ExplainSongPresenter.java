package interfaceadapter.explainsong;

import entity.Country;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import usecase.explainsong.ExplainSongOutputBoundary;
import usecase.explainsong.ExplainSongOutputData;
import usecase.explainsong.RankMove;
import usecase.explainsong.SongFacts;

/** Turns explain-song output data into the text the screen shows. */
public class ExplainSongPresenter implements ExplainSongOutputBoundary {

  private static final DateTimeFormatter DATE_FORMAT =
      DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
  private static final String SEPARATOR = " · ";

  private final ExplainSongViewModel viewModel;
  private final NumberFormat numbers = NumberFormat.getIntegerInstance(Locale.ENGLISH);

  /**
   * Creates a presenter.
   *
   * @param viewModel the view model to update
   */
  public ExplainSongPresenter(ExplainSongViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareSuccessView(ExplainSongOutputData outputData) {
    SongFacts facts = outputData.facts();
    ExplainSongState state = new ExplainSongState();
    state.setHeading(heading(facts));
    state.setCoverArtUrl(outputData.coverArtUrl());
    state.setKeyFacts(keyFacts(facts));
    state.setExplanation(explanation(outputData));
    publish(state);
  }

  @Override
  public void prepareFailView(String errorMessage) {
    ExplainSongState state = new ExplainSongState();
    state.setErrorMessage(errorMessage);
    publish(state);
  }

  private void publish(ExplainSongState state) {
    viewModel.setState(state);
    viewModel.firePropertyChanged();
  }

  private static String heading(SongFacts facts) {
    String heading =
        facts.song().title() + SEPARATOR + String.join(", ", facts.song().artistNames());
    if (facts.genre() != null) {
      heading += SEPARATOR + facts.genre();
    }
    return heading;
  }

  private static String explanation(ExplainSongOutputData outputData) {
    if (outputData.explanation() != null) {
      return outputData.explanation();
    }
    return "AI explanation unavailable: " + outputData.explanationError();
  }

  private List<String> keyFacts(SongFacts facts) {
    List<String> lines = new ArrayList<>();
    if (facts.chartedInCountry()) {
      addChartedLines(lines, facts);
    } else {
      lines.add(notChartedLine(facts));
    }
    lines.add(worldLine(facts));
    if (!facts.otherSongsByArtist().isEmpty()) {
      lines.add(
          "Also by this artist on the chart: " + String.join(", ", facts.otherSongsByArtist()));
    }
    return lines;
  }

  private void addChartedLines(List<String> lines, SongFacts facts) {
    lines.add(rangeLine(facts));
    lines.add(trendLine(facts));
    addIfPresent(lines, moveLine("Biggest jump", facts.biggestJump()));
    addIfPresent(lines, moveLine("Biggest drop", facts.biggestDrop()));
    addIfPresent(lines, peakLine(facts));
    if (facts.reEntry()) {
      lines.add("Re-entered the chart in this period");
    }
    addIfPresent(lines, releaseLine(facts));
    addIfPresent(lines, streamsLine(facts));
  }

  private static void addIfPresent(List<String> lines, String line) {
    if (line != null) {
      lines.add(line);
    }
  }

  private String rangeLine(SongFacts facts) {
    String start = "Now #" + facts.currentRank();
    if (facts.currentRank() == null) {
      start = "Not on the latest chart";
    }
    return start
        + SEPARATOR
        + "best #"
        + facts.bestRank()
        + SEPARATOR
        + "worst #"
        + facts.worstRank()
        + " ("
        + date(facts.windowStart())
        + " – "
        + date(facts.windowEnd())
        + ")";
  }

  private static String trendLine(SongFacts facts) {
    String window =
        " (last "
            + facts.trendWindowDays()
            + " days vs. the "
            + facts.trendWindowDays()
            + " before)";
    return switch (facts.trend()) {
      case RISING -> "Trend: rising" + window;
      case FADING -> "Trend: fading" + window;
      case STEADY -> "Trend: steady" + window;
      case NOT_ENOUGH_DATA -> "Trend: not enough days to tell";
    };
  }

  private String moveLine(String label, RankMove move) {
    if (move == null) {
      return null;
    }
    return label + ": #" + move.fromRank() + " → #" + move.toRank() + " on " + date(move.date());
  }

  private String peakLine(SongFacts facts) {
    if (facts.allTimePeakRank() == null) {
      return null;
    }
    String line =
        "All-time peak #"
            + facts.allTimePeakRank()
            + " on "
            + date(facts.allTimePeakDate())
            + SEPARATOR
            + numbers.format(facts.totalDaysOnChart())
            + " days on the chart";
    if (facts.currentStreak() > 0) {
      line += SEPARATOR + facts.currentStreak() + " in a row";
    }
    return line;
  }

  private String releaseLine(SongFacts facts) {
    LocalDate released = facts.song().releaseDate();
    if (released == null || facts.daysSinceRelease() == null) {
      return null;
    }
    return "Released "
        + date(released)
        + " ("
        + numbers.format(facts.daysSinceRelease())
        + " days before "
        + date(facts.windowEnd())
        + ")";
  }

  private String streamsLine(SongFacts facts) {
    if (facts.totalStreams() == null) {
      return null;
    }
    return "Streams in this period: " + numbers.format(facts.totalStreams());
  }

  private static String notChartedLine(SongFacts facts) {
    return "Not on the "
        + facts.country().displayName()
        + " chart between "
        + date(facts.windowStart())
        + " and "
        + date(facts.windowEnd());
  }

  private static String worldLine(SongFacts facts) {
    List<String> parts = new ArrayList<>();
    for (Country country : Country.values()) {
      Integer rank = facts.latestRankByCountry().get(country);
      Integer best = facts.bestRankByCountry().get(country);
      String name = country.displayName();
      if (rank != null) {
        parts.add(name + " #" + rank);
      } else if (best != null) {
        parts.add(name + " best #" + best + " (left the chart)");
      } else {
        parts.add(name + " not charting");
      }
    }
    return "Around the world: " + String.join(SEPARATOR, parts);
  }

  private static String date(LocalDate date) {
    return DATE_FORMAT.format(date);
  }
}
