package lt.carrisk.quality;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CorrectnessReport {

    private final String title;
    private final List<String> mismatches = new ArrayList<>();
    private int total;

    public CorrectnessReport(String title) {
        this.title = title;
    }

    public void check(CorrectnessDataset.Case testCase, String actualScore, String actualLevel) {
        total++;
        String expectedScore = testCase.expectedScore() == null ? "-" : testCase.expectedScore().toString();
        if (!expectedScore.equals(actualScore) || !testCase.expectedLevel().equals(actualLevel)) {
            mismatches.add(String.format("  #%d %s (%s): laukta %s/%s, gauta %s/%s",
                    testCase.nr(), testCase.description(), testCase.profile(),
                    expectedScore, testCase.expectedLevel(), actualScore, actualLevel));
        }
    }

    public List<String> mismatches() {
        return mismatches;
    }

    public String summary() {
        int matched = total - mismatches.size();
        double percent = total == 0 ? 0 : matched * 100.0 / total;
        StringBuilder text = new StringBuilder();
        text.append("=== ").append(title).append(" ===").append(System.lineSeparator());
        text.append(String.format("Atvejų: %d | Sutapo: %d | Nesutapo: %d | Tikslumas: %.1f %% | Tikslas: 100 %%",
                total, matched, mismatches.size(), percent)).append(System.lineSeparator());
        mismatches.forEach(line -> text.append(line).append(System.lineSeparator()));
        return text.toString();
    }

    public void print(String fileName) {
        String text = summary();
        System.out.println(text);
        try {
            Path dir = Path.of("target");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve(fileName), text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
