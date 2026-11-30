package interface_adapter.view_artist_profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Artist;
import interface_adapter.view_artist_profile.ViewArtistProfileState.ArtistOption;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.view_artist_profile.ArtistChoice;
import use_case.view_artist_profile.ChartStats;
import use_case.view_artist_profile.ViewArtistProfileOutputData;

class ViewArtistProfilePresenterTest {
  private static final LocalDate DAY = LocalDate.of(2026, 9, 11);

  private ViewArtistProfileViewModel viewModel;
  private ViewArtistProfilePresenter presenter;

  @BeforeEach
  void setUp() {
    viewModel = new ViewArtistProfileViewModel();
    presenter = new ViewArtistProfilePresenter(viewModel);
  }

  private static ChartStats stats(String chart) {
    return new ChartStats(chart, 1, DAY, 3, 5.0 / 3, 1, 1802, false);
  }

  @Test
  void success_showsListenersAndEveryChart() {
    presenter.prepareSuccessView(
        new ViewArtistProfileOutputData(
            "Drake", 93_827_617L, 1, List.of(stats("Global"), stats("Canada"))));
    String text = viewModel.getState().getProfileText();
    assertTrue(text.startsWith("Drake\n"));
    assertTrue(text.contains("Monthly listeners: 93,827,617 (rank #1)"));
    assertTrue(text.contains("Charted in: Global, Canada"));
    assertTrue(text.contains("Global\n  Best rank (chart window): #1 on 2026-09-11"));
    assertTrue(text.contains("  Days charted (chart window): 3"));
    assertTrue(text.contains("  Average rank: 1.7"));
    assertTrue(text.contains("  Peak rank since first chart entry: #1"));
    assertTrue(text.contains("  Total days on chart: 1,802"));
    assertTrue(text.indexOf("\nCanada\n") > text.indexOf("\nGlobal\n"));
    assertEquals("", viewModel.getState().getErrorMessage());
    assertTrue(viewModel.getState().getOptions().isEmpty());
  }

  @Test
  void success_unknownListenersShowNotAvailableAndNoRank() {
    presenter.prepareSuccessView(
        new ViewArtistProfileOutputData("Newbie", null, null, List.of(stats("Canada"))));
    String text = viewModel.getState().getProfileText();
    assertTrue(text.contains("Monthly listeners: N/A"));
    assertFalse(text.contains("(rank #"));
    assertTrue(text.contains("Charted in: Canada"));
  }

  @Test
  void success_artistThatNeverCharted_saysSo() {
    presenter.prepareSuccessView(
        new ViewArtistProfileOutputData("Nobody", 1_000L, 5000, List.of()));
    String text = viewModel.getState().getProfileText();
    assertTrue(text.contains("Monthly listeners: 1,000 (rank #5,000)"));
    assertTrue(text.contains("Nobody did not chart in this period."));
    assertFalse(text.contains("Charted in:"));
  }

  @Test
  void selection_buildsOneDistinguishableOptionPerArtist() {
    presenter.prepareSelectionView(
        List.of(
            new ArtistChoice(
                new Artist("spotify:artist:3TVXtAsR1Inumwj472S9r4", "Drake", 93_827_617L, 1),
                List.of("Global", "Canada")),
            new ArtistChoice(
                new Artist("spotify:artist:otherdrake", "Drake", null, null), List.of())));
    List<ArtistOption> options = viewModel.getState().getOptions();
    assertEquals(2, options.size());
    assertEquals("spotify:artist:3TVXtAsR1Inumwj472S9r4", options.get(0).uri());
    assertEquals(
        "Drake · 93,827,617 monthly listeners · charted on Global, Canada", options.get(0).label());
    assertEquals("Drake · listeners unknown · no chart data", options.get(1).label());
    assertEquals(options.get(1).label(), options.get(1).toString());
    assertTrue(viewModel.getState().getPrompt().contains("Several artists"));
    assertEquals("", viewModel.getState().getProfileText());
    assertEquals("", viewModel.getState().getErrorMessage());
  }

  @Test
  void fail_showsMessageAndClearsEverythingElse() {
    presenter.prepareFailView("Artist not found: Zzz");
    ViewArtistProfileState state = viewModel.getState();
    assertEquals("Artist not found: Zzz", state.getErrorMessage());
    assertEquals("", state.getProfileText());
    assertTrue(state.getOptions().isEmpty());
  }

  @Test
  void everyViewNotifiesListeners() {
    AtomicInteger notifications = new AtomicInteger();
    viewModel.addPropertyChangeListener(event -> notifications.incrementAndGet());
    presenter.prepareFailView("x");
    presenter.prepareSuccessView(new ViewArtistProfileOutputData("A", null, null, List.of()));
    presenter.prepareSelectionView(List.of());
    assertEquals(3, notifications.get());
  }

  @Test
  void success_totalDaysAtTheCapIsLabelled() {
    presenter.prepareSuccessView(
        new ViewArtistProfileOutputData(
            "Taylor Swift",
            1L,
            1,
            List.of(new ChartStats("Global", 1, DAY, 3, 1.0, 1, 1845, true))));
    assertTrue(
        viewModel
            .getState()
            .getProfileText()
            .contains("Total days on chart: 1,845 (every day since the artist chart began)"));
  }
}
