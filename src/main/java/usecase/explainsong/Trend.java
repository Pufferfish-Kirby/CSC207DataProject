package usecase.explainsong;

/** The direction a song's recent chart ranks are moving. */
public enum Trend {
  /** Recent ranks are clearly better than the ones before. */
  RISING,
  /** Recent ranks are clearly worse than the ones before. */
  FADING,
  /** Recent ranks are about the same as the ones before. */
  STEADY,
  /** Too few chart days to tell. */
  NOT_ENOUGH_DATA
}
