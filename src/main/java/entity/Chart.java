package entity;

/**
 * The four charts in the data, in display order (Global first, then the rest alphabetically).
 */
public enum Chart {
    GLOBAL("global", "Global"),
    CANADA("ca", "Canada"),
    UNITED_KINGDOM("gb", "United Kingdom"),
    UNITED_STATES("us", "United States");

    private final String code;
    private final String displayName;

    Chart(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    /**
     * Returns the code used in the CSV files.
     *
     * @return the code, such as "ca"
     */
    public String getCode() {
        return code;
    }

    /**
     * Returns the name shown on screen.
     *
     * @return the display name, such as "Canada"
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Finds a chart by its CSV code.
     *
     * @param code the code from the data file
     * @return the matching chart, or null if there is none
     */
    public static Chart fromCode(String code) {
        for (Chart chart : values()) {
            if (chart.code.equals(code)) {
                return chart;
            }
        }
        return null;
    }
}