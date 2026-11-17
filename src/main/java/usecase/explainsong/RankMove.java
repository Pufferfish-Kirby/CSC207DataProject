package usecase.explainsong;

import java.time.LocalDate;

/**
 * A rank change between two consecutive days.
 *
 * @param date the date of the new rank
 * @param fromRank the rank the day before
 * @param toRank the rank on {@code date}
 */
public record RankMove(LocalDate date, int fromRank, int toRank) {}
