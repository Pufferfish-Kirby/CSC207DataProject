package interface_adapter.song_history;

import static org.junit.jupiter.api.Assertions.assertEquals;

import entity.Song;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SongHistoryPresenterTest {
  private final SongHistoryViewModel viewModel = new SongHistoryViewModel();
  private final SongHistoryPresenter presenter = new SongHistoryPresenter(viewModel);

  @Test
  void severalMatches_listsEveryOneAndAsksForAPick() {
    presenter.prepareSelectionView(songs(2));

    assertEquals(
        "Several songs match. Choose one, then click Look up.", viewModel.getState().message());
    assertEquals(2, viewModel.getState().choices().size());
  }

  @Test
  void moreThanFiftyMatches_showsTheFirstFiftyAndSaysSo() {
    presenter.prepareSelectionView(songs(51));

    assertEquals(
        "Showing the first 50 matches. Add keywords to narrow the list.",
        viewModel.getState().message());
    assertEquals(50, viewModel.getState().choices().size());
    assertEquals("uri0", viewModel.getState().choices().getFirst().uri());
  }

  private static List<Song> songs(int count) {
    return IntStream.range(0, count)
        .mapToObj(i -> new Song("uri" + i, "Title " + i, "Artist", null))
        .toList();
  }
}
