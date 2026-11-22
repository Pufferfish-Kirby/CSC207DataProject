package use_case.view_artist_profile;

import entity.Artist;
import entity.Chart;
import entity.ChartEntry;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** The View Artist Profile use case: works out an artist's stats on every chart they appear on. */
public class ViewArtistProfileInteractor implements ViewArtistProfileInputBoundary {
    private static final int MAX_OPTIONS = 5;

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
        String name = inputData.artistName() == null ? "" : inputData.artistName().trim();
        if (name.isEmpty()) {
            presenter.prepareFailView("Please enter an artist name.");
            return;
        }

        List<Artist> matches = findMatches(name);
        if (matches.isEmpty()) {
            presenter.prepareFailView("Artist not found: " + name);
            return;
        }
        if (matches.size() > 1) {
            presenter.prepareFailView(optionsMessage(name, matches));
            return;
        }

        Artist artist = matches.get(0);
        List<ChartStats> stats = new ArrayList<>();
        for (Chart chart : Chart.values()) {
            List<ChartEntry> entries = dataAccess.getChartEntries(artist.uri(), chart);
            if (!entries.isEmpty()) {
                stats.add(computeStats(chart, entries));
            }
        }
        presenter.prepareSuccessView(
                new ViewArtistProfileOutputData(
                        artist.name(), artist.monthlyListeners(), artist.monthlyListenersRank(), stats));
    }

    private List<Artist> findMatches(String name) {
        List<Artist> all = dataAccess.findArtistsByName(name);
        List<Artist> exact = new ArrayList<>();
        for (Artist artist : all) {
            if (artist.name().toLowerCase(Locale.ROOT).equals(name.toLowerCase(Locale.ROOT))) {
                exact.add(artist);
            }
        }
        List<Artist> chosen = exact.isEmpty() ? new ArrayList<>(all) : exact;
        chosen.sort(
                Comparator.comparing(
                        Artist::monthlyListeners, Comparator.nullsLast(Comparator.reverseOrder())));
        return chosen;
    }

    private String optionsMessage(String name, List<Artist> matches) {
        StringBuilder message = new StringBuilder("Several artists match \"" + name + "\":\n");
        int shown = Math.min(MAX_OPTIONS, matches.size());
        for (int i = 0; i < shown; i++) {
            Artist artist = matches.get(i);
            String listeners =
                    artist.monthlyListeners() == null
                            ? "listeners unknown"
                            : String.format("%,d monthly listeners", artist.monthlyListeners());
            message.append("- ").append(artist.name()).append(" (").append(listeners).append(")\n");
        }
        message.append("Please type the full name of one of them.");
        return message.toString();
    }

    private ChartStats computeStats(Chart chart, List<ChartEntry> entries) {
        int best = Integer.MAX_VALUE;
        LocalDate bestDate = null;
        long sum = 0;
        Set<LocalDate> dates = new HashSet<>();
        ChartEntry latest = null;

        for (ChartEntry entry : entries) {
            dates.add(entry.date());
            sum += entry.rank();
            if (entry.rank() < best || (entry.rank() == best && entry.date().isBefore(bestDate))) {
                best = entry.rank();
                bestDate = entry.date();
            }
            if (latest == null || entry.date().isAfter(latest.date())) {
                latest = entry;
            }
        }
        double average = (double) sum / entries.size();
        return new ChartStats(
                chart.getDisplayName(),
                best,
                bestDate,
                dates.size(),
                average,
                latest.peakRank(),
                latest.daysOnChart());
    }
}
