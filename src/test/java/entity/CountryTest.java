package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CountryTest {

  @Test
  void fromCode_findsCanada() {
    assertEquals(Country.CANADA, Country.fromCode("ca"));
  }

  @Test
  void fromDisplayName_findsUk() {
    assertEquals(Country.UK, Country.fromDisplayName("UK"));
  }

  @Test
  void fromCode_unknown_throws() {
    assertThrows(IllegalArgumentException.class, () -> Country.fromCode("fr"));
  }

  @Test
  void fromDisplayName_unknown_throws() {
    assertThrows(IllegalArgumentException.class, () -> Country.fromDisplayName("France"));
  }
}
