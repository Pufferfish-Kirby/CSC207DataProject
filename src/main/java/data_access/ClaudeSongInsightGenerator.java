package data_access;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.TextBlock;
import entity.Country;
import entity.RankMove;
import entity.Trend;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import use_case.explain_song.InsightUnavailableException;
import use_case.explain_song.SongFacts;
import use_case.explain_song.SongInsightGenerator;

/** Asks Claude to explain a song's chart run, using only the facts it is given. */
public class ClaudeSongInsightGenerator implements SongInsightGenerator {
  static final String MODEL = "claude-opus-5-5";
  static final long MAX_TOKENS = 16000L;
  static final String SYSTEM_PROMPT =
      "You explain Spotify chart performance to music fans in plain, friendly language. Use only"
          + " the facts in the user's message. Do not invent numbers, dates, events, or background"
          + " about the artist or song, and do not guess at facts that are missing. Write 120 to"
          + " 200 words in short paragraphs, with no headings or bullet lists. Explain what the"
          + " numbers mean: whether the song is a lasting hit or a short burst, whether it is"
          + " rising, fading or steady, and how it compares across countries. If the fan asked a"
          + " question, end with a paragraph that starts with \"Your question:\" and answer it"
          + " using only the facts; if the facts cannot answer it, say so honestly.";

  /** How hard the model thinks before answering. Medium trades a little speed for better text. */
  static final OutputConfig.Effort EFFORT = OutputConfig.Effort.MEDIUM;

  /** The environment variable that holds the Anthropic API key. */
  public static final String API_KEY_VARIABLE = "ANTHROPIC_API_KEY";

  private static final String NOT_AVAILABLE = "not available";
  private static final DateTimeFormatter DATE_FORMAT =
      DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);

  private final String apiKey;
  private AnthropicClient client;

  /**
   * Creates the generator. {@code Main} reads the key with {@link EnvFileSettings}, so it can come
   * from a real environment variable or the {@code .env} file.
   *
   * @param apiKey the Anthropic API key, or null if none is set
   */
  public ClaudeSongInsightGenerator(String apiKey) {
    this.apiKey = apiKey;
  }

  /**
   * Sends the facts to Claude. The app calls this through {@link SongInsightProxy}, which checks
   * the API key and reuses earlier answers first. The key check here is a backup, so this class
   * still keeps the interface's promise when used on its own.
   */
  @Override
  public String explain(SongFacts facts, String question) throws InsightUnavailableException {
    if (!SongInsightProxy.hasKey(apiKey)) {
      throw new InsightUnavailableException(SongInsightProxy.NO_KEY_MESSAGE);
    }
    MessageCreateParams params =
        MessageCreateParams.builder()
            .model(MODEL)
            .maxTokens(MAX_TOKENS)
            .system(SYSTEM_PROMPT)
            .outputConfig(OutputConfig.builder().effort(EFFORT).build())
            .addUserMessage(buildUserPrompt(facts, question))
            .build();
    try {
      Message message = getClient().messages().create(params);
      return extractText(message);
    } catch (AnthropicException e) {
      throw new InsightUnavailableException(failureMessage(e));
    }
  }

  /**
   * Turns any SDK error into a short, user-safe reason. Every SDK exception, including ones that do
   * not extend the service exception, ends up here so the generator only ever throws {@link
   * InsightUnavailableException}.
   *
   * @param e the SDK error
   * @return the reason to show the fan
   */
  static String failureMessage(AnthropicException e) {
    if (e instanceof UnauthorizedException) {
      return "the API key was rejected";
    }
    if (e instanceof RateLimitException) {
      return "too many requests, try again in a minute";
    }
    if (e instanceof AnthropicIoException) {
      return "could not reach the AI service (check your internet)";
    }
    return "the AI service returned an error";
  }

  private synchronized AnthropicClient getClient() {
    if (client == null) {
      // fromEnv() keeps the SDK's other settings; the key we were given takes priority.
      client = AnthropicOkHttpClient.builder().fromEnv().apiKey(apiKey).build();
    }
    return client;
  }

  private static String extractText(Message message) throws InsightUnavailableException {
    Optional<StopReason> stop = message.stopReason();
    if (stop.isPresent() && StopReason.REFUSAL.equals(stop.get())) {
      throw new InsightUnavailableException("the AI declined to answer");
    }
    String text =
        message.content().stream()
            .map(ContentBlock::text)
            .flatMap(Optional::stream)
            .map(TextBlock::text)
            .collect(Collectors.joining())
            .strip();
    if (text.isEmpty()) {
      throw new InsightUnavailableException("the AI service returned an error");
    }
    return text;
  }

  /**
   * Builds the user message holding every fact, one labelled line each.
   *
   * @param facts the chart facts
   * @param question the fan's question, or blank for none
   * @return the prompt text
   */
  static String buildUserPrompt(SongFacts facts, String question) {
    StringBuilder sb = new StringBuilder();
    line(sb, "Song", facts.song().title());
    line(sb, "Artists", String.join(", ", facts.song().artists()));
    line(sb, "Genre", facts.genre() == null ? "unknown" : facts.genre());
    line(sb, "Country", facts.country().displayName());
    line(sb, "Period", date(facts.windowStart()) + " to " + date(facts.windowEnd()));
    line(
        sb,
        "Current rank",
        facts.chartedInCountry() ? value(facts.currentRank()) : "not on this chart in the period");
    line(sb, "Best rank in period", value(facts.bestRank()));
    line(sb, "Worst rank in period", value(facts.worstRank()));
    line(sb, "Days charted in period", String.valueOf(facts.daysCharted()));
    line(sb, "Trend", trend(facts.trend()));
    if (facts.trendWindowDays() > 0) {
      line(
          sb,
          "Trend window",
          "last "
              + facts.trendWindowDays()
              + " days vs. the "
              + facts.trendWindowDays()
              + " before");
    }
    line(sb, "Biggest jump", move(facts.biggestJump()));
    line(sb, "Biggest drop", move(facts.biggestDrop()));
    if (facts.currentStreak() > 0) {
      line(sb, "Current streak", facts.currentStreak() + " days in a row");
    }
    if (facts.reEntry()) {
      line(sb, "Re-entered the chart in the period", "yes");
    }
    if (facts.song().releaseDate() != null && facts.daysSinceRelease() != null) {
      line(
          sb,
          "Release date",
          date(facts.song().releaseDate())
              + " ("
              + facts.daysSinceRelease()
              + " days before "
              + date(facts.windowEnd())
              + ")");
    }
    line(
        sb,
        "All-time peak",
        facts.allTimePeakRank() == null
            ? NOT_AVAILABLE
            : "#" + facts.allTimePeakRank() + " on " + date(facts.allTimePeakDate()));
    line(sb, "Days on chart (all time)", value(facts.totalDaysOnChart()));
    line(
        sb,
        "Streams in period",
        facts.totalStreams() == null
            ? NOT_AVAILABLE
            : String.format(Locale.ENGLISH, "%,d", facts.totalStreams()));
    line(sb, "Around the world", world(facts.latestRankByCountry(), facts.bestRankByCountry()));
    List<String> others = facts.otherSongsByArtist();
    line(
        sb,
        "Other songs by the artist on this chart",
        others == null || others.isEmpty() ? "none" : String.join(", ", others));
    sb.append('\n');
    if (question == null || question.isBlank()) {
      sb.append("The fan did not ask a question.");
    } else {
      sb.append("Fan's question: ").append(question.strip());
    }
    return sb.toString();
  }

  private static void line(StringBuilder sb, String label, String text) {
    sb.append(label).append(": ").append(text).append('\n');
  }

  private static String value(Object item) {
    return item == null ? NOT_AVAILABLE : String.valueOf(item);
  }

  private static String date(LocalDate date) {
    return date == null ? NOT_AVAILABLE : DATE_FORMAT.format(date);
  }

  private static String trend(Trend trend) {
    if (trend == null) {
      return NOT_AVAILABLE;
    }
    return switch (trend) {
      case RISING -> "rising";
      case FADING -> "fading";
      case STEADY -> "steady";
      case NOT_ENOUGH_DATA -> "not enough data";
    };
  }

  private static String move(RankMove move) {
    if (move == null) {
      return NOT_AVAILABLE;
    }
    return "#" + move.fromRank() + " → #" + move.toRank() + " on " + date(move.date());
  }

  private static String world(Map<Country, Integer> ranks, Map<Country, Integer> bests) {
    if (ranks == null || bests == null) {
      return NOT_AVAILABLE;
    }
    return Arrays.stream(Country.values())
        .map(
            country -> {
              Integer rank = ranks.get(country);
              Integer best = bests.get(country);
              if (rank != null) {
                return country.displayName() + " #" + rank;
              }
              if (best != null) {
                return country.displayName() + " best #" + best + " (left the chart)";
              }
              return country.displayName() + " not charting";
            })
        .collect(Collectors.joining(" · "));
  }
}
