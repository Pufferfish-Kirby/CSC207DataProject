package interface_adapter.favourites;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.favourites.FavouritesInputBoundary;
import use_case.favourites.FavouritesInputData;

class FavouritesControllerTest {
  private final List<String> calls = new ArrayList<>();
  private final FavouritesController controller =
      new FavouritesController(new RecordingInteractor());

  @Test
  void controller_add_passesUriAndMarket() {
    controller.add("spotify:track:a", "ca");

    assertEquals(List.of("add " + FavouritesInputData.forSong("spotify:track:a", "ca")), calls);
  }

  @Test
  void controller_eachAction_buildsMatchingInput() {
    controller.show("us");
    controller.search("golden", "gb");
    controller.remove("spotify:track:b", "global");

    assertEquals(
        List.of(
            "show " + FavouritesInputData.forShow("us"),
            "search " + FavouritesInputData.forSearch("golden", "gb"),
            "remove " + FavouritesInputData.forSong("spotify:track:b", "global")),
        calls);
  }

  private final class RecordingInteractor implements FavouritesInputBoundary {
    @Override
    public void show(FavouritesInputData inputData) {
      calls.add("show " + inputData);
    }

    @Override
    public void search(FavouritesInputData inputData) {
      calls.add("search " + inputData);
    }

    @Override
    public void add(FavouritesInputData inputData) {
      calls.add("add " + inputData);
    }

    @Override
    public void remove(FavouritesInputData inputData) {
      calls.add("remove " + inputData);
    }
  }
}
