package interface_adapter.explain_song;

import java.util.ArrayList;
import java.util.List;

/** What the explain-song screen shows: heading, cover art, fact lines, explanation and error. */
public class ExplainSongState {

  private String heading = "";
  private String coverArtUrl;
  private List<String> keyFacts = new ArrayList<>();
  private String explanation = "";
  private String errorMessage = "";

  /**
   * Returns the heading line.
   *
   * @return the heading
   */
  public String getHeading() {
    return heading;
  }

  /**
   * Sets the heading line.
   *
   * @param heading the heading
   */
  public void setHeading(String heading) {
    this.heading = heading;
  }

  /**
   * Returns the cover art image URL.
   *
   * @return the URL, or null when there is no cover art
   */
  public String getCoverArtUrl() {
    return coverArtUrl;
  }

  /**
   * Sets the cover art image URL.
   *
   * @param coverArtUrl the URL, or null
   */
  public void setCoverArtUrl(String coverArtUrl) {
    this.coverArtUrl = coverArtUrl;
  }

  /**
   * Returns the key fact lines.
   *
   * @return the fact lines
   */
  public List<String> getKeyFacts() {
    return keyFacts;
  }

  /**
   * Sets the key fact lines.
   *
   * @param keyFacts the fact lines
   */
  public void setKeyFacts(List<String> keyFacts) {
    this.keyFacts = keyFacts;
  }

  /**
   * Returns the explanation text.
   *
   * @return the explanation
   */
  public String getExplanation() {
    return explanation;
  }

  /**
   * Sets the explanation text.
   *
   * @param explanation the explanation
   */
  public void setExplanation(String explanation) {
    this.explanation = explanation;
  }

  /**
   * Returns the error message.
   *
   * @return the error message, or an empty string when there is none
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  /**
   * Sets the error message.
   *
   * @param errorMessage the error message
   */
  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }
}
