package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EnvFileSettingsTest {
  private static final String KEY = "ANTHROPIC_API_KEY";
  private static final UnaryOperator<String> NO_ENVIRONMENT = name -> null;

  @TempDir Path folder;

  private void writeEnvFile(String text) throws IOException {
    Files.writeString(folder.resolve(".env"), text);
  }

  @Test
  void readsTheKeyFromTheEnvFile() throws IOException {
    writeEnvFile("KAGGLE_KEY=kaggle-value\nANTHROPIC_API_KEY=sk-ant-from-file\n");
    assertEquals("sk-ant-from-file", new EnvFileSettings(folder, NO_ENVIRONMENT).get(KEY));
  }

  @Test
  void handlesWindowsLineEndingsQuotesAndComments() throws IOException {
    writeEnvFile("# Kaggle\r\nKAGGLE_KEY=abc\r\nANTHROPIC_API_KEY=\"sk-ant-quoted\"\r\n");
    assertEquals("sk-ant-quoted", new EnvFileSettings(folder, NO_ENVIRONMENT).get(KEY));
  }

  @Test
  void realEnvironmentVariableWinsOverTheFile() throws IOException {
    writeEnvFile("ANTHROPIC_API_KEY=sk-ant-from-file\n");
    final Map<String, String> environment = Map.of(KEY, "sk-ant-from-environment");
    assertEquals("sk-ant-from-environment", new EnvFileSettings(folder, environment::get).get(KEY));
  }

  @Test
  void blankEnvironmentVariableFallsBackToTheFile() throws IOException {
    writeEnvFile("ANTHROPIC_API_KEY=sk-ant-from-file\n");
    final Map<String, String> environment = Map.of(KEY, "  ");
    assertEquals("sk-ant-from-file", new EnvFileSettings(folder, environment::get).get(KEY));
  }

  @Test
  void missingFileGivesNullInsteadOfAnError() {
    assertNull(new EnvFileSettings(folder, NO_ENVIRONMENT).get(KEY));
  }

  @Test
  void fileWithoutTheKeyOrWithABlankValueGivesNull() throws IOException {
    writeEnvFile("KAGGLE_KEY=abc\n");
    assertNull(new EnvFileSettings(folder, NO_ENVIRONMENT).get(KEY));
    writeEnvFile("ANTHROPIC_API_KEY=\n");
    assertNull(new EnvFileSettings(folder, NO_ENVIRONMENT).get(KEY));
  }

  @Test
  void malformedLineIsSkippedAndTheRestIsStillRead() throws IOException {
    writeEnvFile("this line has no equals sign\nANTHROPIC_API_KEY=sk-ant-ok\n");
    assertEquals("sk-ant-ok", new EnvFileSettings(folder, NO_ENVIRONMENT).get(KEY));
  }

  /** Some Windows editors save UTF-16 with a byte order mark, which is not valid UTF-8. */
  private void writeUtf16EnvFile() throws IOException {
    final byte[] bom = {(byte) 0xFF, (byte) 0xFE};
    final byte[] text = "ANTHROPIC_API_KEY=sk-ant-utf16\n".getBytes(StandardCharsets.UTF_16LE);
    final byte[] bytes = new byte[bom.length + text.length];
    System.arraycopy(bom, 0, bytes, 0, bom.length);
    System.arraycopy(text, 0, bytes, bom.length, text.length);
    Files.write(folder.resolve(".env"), bytes);
  }

  @Test
  void unreadableFile_environmentKeyStillWins() throws IOException {
    writeUtf16EnvFile();
    final Map<String, String> environment = Map.of(KEY, "sk-ant-from-environment");
    assertEquals("sk-ant-from-environment", new EnvFileSettings(folder, environment::get).get(KEY));
  }

  @Test
  void unreadableFile_noEnvironmentKey_givesNullInsteadOfAnError() throws IOException {
    writeUtf16EnvFile();
    assertNull(new EnvFileSettings(folder, NO_ENVIRONMENT).get(KEY));
  }
}
