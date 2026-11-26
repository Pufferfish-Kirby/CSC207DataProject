package use_case.view_artist_profile;

import entity.Artist;
import entity.ArtistPerformance;
import entity.Country;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** The View Artist Profile use case: works out an artist's stats on every chart they appear on. */
public class ViewArtistProfileInteractor implements ViewArtistProfileInputBoundary {
  private static final int MAX_OPTIONS = 50;
  private static final List<Country> DISPLAY_ORDER =
      List.of(Country.GLOBAL, Country.CANADA, Country.UK, Country.US);
  private static final Comparator<Long> MOST_LISTENERS_FIRST =
      Comparator.nullsLast(Comparator.<Long>reverseOrder());

  private final ViewArtistProfileDataAccessInterface dataAccess;
  private final ViewArtistProfileOutputBoundary presenter;

  /**
   * Creates the interactor.
   *
   * @param dataAccess where artists and chart rows come from
   * @param presenter where results are sent
   */
  public ViewArtistProfileInteractor(
      ViewArtistProfileDataAccessInterface dataAccess, ViewArtistProfileOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.presenter = presenter;
  }

  @Override
  public void execute(ViewArtistProfileInputData inputData) {
    String uri = inputData.artistUri() == null ? "" : inputData.artistUri().trim();
    if (!uri.isEmpty()) {
      Optional<Artist> chosen = dataAccess.findArtistByUri(uri);
      if (chosen.isEmpty()) {
        presenter.prepareFailView("Artist not found: " + uri);
      } else {
        showProfile(chosen.get());
      }
      return;
    }

    String name = inputData.artistName() == null ? "" : inputData.artistName().trim();
    if (name.isEmpty()) {
      presenter.prepareFailView("Please enter an artist name.");
      return;
    }

    List<Artist> matches = dataAccess.findArtistsByName(name);
    if (matches.isEmpty()) {
      presenter.prepareFailView("Artist not found: " + name);
    } else if (matches.size() > 1) {
      presenter.prepareSelectionView(choicesFor(name, matches));
    } else {
      showProfile(matches.get(0));
    }
  }

  private void showProfile(Artist artist) {
    List<ChartStats> stats = new ArrayList<>();
    for (Country country : DISPLAY_ORDER) {
      List<ArtistPerformance> rows = dataAccess.getPerformances(artist.uri(), country);
      if (!rows.isEmpty()) {
        stats.add(computeStats(country, rows));
      }
    }
    presenter.prepareSuccessView(
        new ViewArtistProfileOutputData(
            artist.name(), artist.monthlyListeners(), artist.monthlyListenersRank(), stats));
  }

  /**
   * Orders the dropdown: artists whose name is exactly what was typed come first (the ones that
   * charted before the ones that did not), then every other artist whose name contains the typed
   * text, from most monthly listeners to fewest. The list is cut off at {@code MAX_OPTIONS}.
   */
  private List<ArtistChoice> choicesFor(String name, List<Artist> matches) {
    String wanted = name.toLowerCase(Locale.ROOT);
    List<ArtistChoice> exact = new ArrayList<>();
    List<Artist> others = new ArrayList<>();
    for (Artist artist : matches) {
      if (artist.name().toLowerCase(Locale.ROOT).equals(wanted)) {
        exact.add(new ArtistChoice(artist, chartedOn(artist)));
      } else {
        others.add(artist);
      }
    }
    exact.sort(
        Comparator.comparingInt((ArtistChoice choice) -> choice.chartedOn().size())
            .reversed()
            .thenComparing(choice -> choice.artist().monthlyListeners(), MOST_LISTENERS_FIRST));
    others.sort(Comparator.comparing(Artist::monthlyListeners, MOST_LISTENERS_FIRST));

    List<ArtistChoice> choices = new ArrayList<>(exact);
    for (Artist artist : others) {
      if (choices.size() >= MAX_OPTIONS) {
        break;
      }
      choices.add(new ArtistChoice(artist, chartedOn(artist)));
    }
    return new ArrayList<>(choices.subList(0, Math.min(MAX_OPTIONS, choices.size())));
  }

  private List<String> chartedOn(Artist artist) {
    List<String> names = new ArrayList<>();
    for (Country country : DISPLAY_ORDER) {
      if (!dataAccess.getPerformances(artist.uri(), country).isEmpty()) {
        names.add(country.displayName());
      }
    }
    return names;
  }

  private ChartStats computeStats(Country country, List<ArtistPerformance> rows) {
    int best = Integer.MAX_VALUE;
    LocalDate bestDate = null;
    long sum = 0;
    Set<LocalDate> dates = new HashSet<>();
    ArtistPerformance latest = null;

    for (ArtistPerformance row : rows) {
      dates.add(row.date());
      sum += row.rank();
      if (row.rank() < best || (row.rank() == best && row.date().isBefore(bestDate))) {
        best = row.rank();
        bestDate = row.date();
      }
      if (latest == null || row.date().isAfter(latest.date())) {
        latest = row;
      }
    }
    double average = (double) sum / rows.size();
    return new ChartStats(
        country.displayName(),
        best,
        bestDate,
        dates.size(),
        average,
        latest.peakRank(),
        latest.daysOnChart());
  }
}
