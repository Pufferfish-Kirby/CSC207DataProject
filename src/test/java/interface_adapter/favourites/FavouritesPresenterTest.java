package interface_adapter.favourites;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.ChartEntry;
import entity.Song;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.favourites.FavouriteRow;
import use_case.favourites.FavouritesOutputData;

class FavouritesPresenterTest {
  private static final Song GOLDEN =
      new Song("spotify:track:a", "Golden", "HUNTR/X|EJAE", LocalDate.of(2025, 6, 20));
  private static final Song UNDATED = new Song("spotify:track:u", "Undated", "Someone", null);
  private static final ChartEntry LATEST =
      new ChartEntry(
          LocalDate.of(2026, 11, 8),
          "ca",
          4,
          1_000L,
          1,
          LocalDate.of(2025, 9, 1),
          100,
          10,
          "NO_CHANGE");

  private FavouritesViewModel viewModel;
  private FavouritesPresenter presenter;

  @BeforeEach
  void setUp() {
    viewModel = new FavouritesViewModel();
    presenter = new FavouritesPresenter(viewModel);
  }

  @Test
  void choiceLabel_includesYear() {
    presenter.prepareSuccessView(output("ca", List.of(), List.of(GOLDEN)));

    assertEquals(List.of("Golden – HUNTR/X, EJAE (2025)"), viewModel.getState().choiceLabels());
    assertEquals(List.of(GOLDEN.uri()), viewModel.getState().choiceUris());
  }

  @Test
  void choiceLabel_withoutReleaseDate_omitsYear() {
    presenter.prepareSuccessView(output("ca", List.of(), List.of(UNDATED)));

    assertEquals(List.of("Undated – Someone"), viewModel.getState().choiceLabels());
  }

  @Test
  void rowLabel_charted() {
    FavouriteRow row = new FavouriteRow(GOLDEN, Optional.of(LATEST), OptionalInt.of(1));

    presenter.prepareSuccessView(output("ca", List.of(row), List.of()));

    FavouritesState state = viewModel.getState();
    assertEquals(
        List.of("Golden – HUNTR/X, EJAE  ·  latest #4 on 2026-11-08  ·  best #1"),
        state.favouriteLabels());
    assertEquals(List.of(GOLDEN.uri()), state.favouriteUris());
    assertEquals("ca", state.market());
    assertTrue(state.editable());
  }

  @Test
  void rowLabel_notCharted_usesMarketName() {
    FavouriteRow row = new FavouriteRow(GOLDEN, Optional.empty(), OptionalInt.empty());

    presenter.prepareSuccessView(output("gb", List.of(row), List.of()));

    assertEquals(
        List.of("Golden – HUNTR/X, EJAE  ·  not charted in UK"),
        viewModel.getState().favouriteLabels());
  }

  @Test
  void failView_keepsListsAndReplacesMessage() {
    FavouriteRow row = new FavouriteRow(GOLDEN, Optional.empty(), OptionalInt.empty());
    presenter.prepareSuccessView(output("ca", List.of(row), List.of(UNDATED)));

    presenter.prepareFailView("No songs match: zzz");

    FavouritesState state = viewModel.getState();
    assertEquals("No songs match: zzz", state.message());
    assertEquals(1, state.favouriteLabels().size());
    assertEquals(1, state.choiceLabels().size());
    assertTrue(state.editable());
  }

  @Test
  void searchFailView_clearsChoicesKeepsFavourites() {
    FavouriteRow row = new FavouriteRow(GOLDEN, Optional.empty(), OptionalInt.empty());
    presenter.prepareSuccessView(output("ca", List.of(row), List.of(UNDATED)));

    presenter.prepareSearchFailView("No songs match: zzz");

    FavouritesState state = viewModel.getState();
    assertEquals("No songs match: zzz", state.message());
    assertEquals(List.of(), state.choiceLabels());
    assertEquals(List.of(), state.choiceUris());
    assertEquals(1, state.favouriteLabels().size());
    assertTrue(state.editable());
  }

  @Test
  void unreadableView_clearsListAndDisablesEditing() {
    FavouriteRow row = new FavouriteRow(GOLDEN, Optional.empty(), OptionalInt.empty());
    presenter.prepareSuccessView(output("us", List.of(row), List.of(UNDATED)));

    presenter.prepareUnreadableView("Couldn't read your favourites file (x).");

    FavouritesState state = viewModel.getState();
    assertEquals("Couldn't read your favourites file (x).", state.message());
    assertEquals(List.of(), state.favouriteLabels());
    assertEquals(List.of(), state.choiceLabels());
    assertEquals("us", state.market());
    assertFalse(state.editable());
  }

  @Test
  void initialState_isCanadaEditableAndEmpty() {
    FavouritesState state = new FavouritesViewModel().getState();

    assertEquals("ca", state.market());
    assertTrue(state.editable());
    assertEquals(List.of(), state.favouriteLabels());
  }

  private static FavouritesOutputData output(
      String market, List<FavouriteRow> rows, List<Song> choices) {
    return new FavouritesOutputData(market, rows, choices, "");
  }
}
