package entity;

/** A chart market that the dataset covers. */
public enum Country {
  /** Canada, the default market. */
  CANADA("ca", "Canada"),
  /** United States. */
  US("us", "US"),
  /** United Kingdom. */
  UK("gb", "UK"),
  /** The worldwide chart. */
  GLOBAL("global", "Global");

  private final String code;
  private final String displayName;

  Country(String code, String displayName) {
    this.code = code;
    this.displayName = displayName;
  }

  /**
   * Returns the lowercase code used in the data files.
   *
   * @return the country code, for example {@code ca}
   */
  public String code() {
    return code;
  }

  /**
   * Returns the name shown to users.
   *
   * @return the display name, for example {@code Canada}
   */
  public String displayName() {
    return displayName;
  }

  /**
   * Finds a country by its data-file code.
   *
   * @param code the lowercase code
   * @return the matching country
   * @throws IllegalArgumentException if no country has that code
   */
  public static Country fromCode(String code) {
    for (Country country : values()) {
      if (country.code.equals(code)) {
        return country;
      }
    }
    throw new IllegalArgumentException("Unknown country code: " + code);
  }

  /**
   * Finds a country by its display name.
   *
   * @param displayName the name shown to users
   * @return the matching country
   * @throws IllegalArgumentException if no country has that display name
   */
  public static Country fromDisplayName(String displayName) {
    for (Country country : values()) {
      if (country.displayName.equals(displayName)) {
        return country;
      }
    }
    throw new IllegalArgumentException("Unknown country: " + displayName);
  }
}
