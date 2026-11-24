package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import org.junit.jupiter.api.Test;

class ChartTest {
  @Test
  void resolvesAllFourDatasetMarketsAndSkipsUnsupportedRows() {
    Map<String, Chart> markets =
        Map.of(
            "gb",
            Chart.UNITED_KINGDOM,
            "ca",
            Chart.CANADA,
            "us",
            Chart.UNITED_STATES,
            "global",
            Chart.GLOBAL);
    markets.forEach(
        (code, chart) -> {
          assertEquals(chart, Chart.fromCode(code));
          assertEquals(code, chart.getCode());
        });
    assertNull(Chart.fromCode("fr"));
  }
}
