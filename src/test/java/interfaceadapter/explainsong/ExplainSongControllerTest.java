package interfaceadapter.explainsong;

import static org.junit.jupiter.api.Assertions.assertEquals;

import entity.Country;
import org.junit.jupiter.api.Test;
import usecase.explainsong.ExplainSongInputBoundary;
import usecase.explainsong.ExplainSongInputData;

class ExplainSongControllerTest {

  private static class FakeInteractor implements ExplainSongInputBoundary {
    private ExplainSongInputData last;

    @Override
    public void execute(ExplainSongInputData inputData) {
      last = inputData;
    }
  }

  @Test
  void controller_mapsCountryName() {
    FakeInteractor fake = new FakeInteractor();
    new ExplainSongController(fake).execute("T", "A", "UK", "q");
    assertEquals(new ExplainSongInputData("T", "A", Country.UK, "q"), fake.last);
  }
}
