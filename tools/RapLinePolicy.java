import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Test-only 4/6/8 line profile by mob role; does not change encounter difficulty. */
final class RapLinePolicy {
    private RapLinePolicy() { }

    static Map<String, Integer> load(Path path) throws IOException {
        Map<String, Integer> policy = new LinkedHashMap<>();
        for (String raw : Files.readAllLines(path)) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] parts = line.split("\\t");
            if (parts.length != 2) throw new AssertionError("Invalid rap line policy row: " + raw);
            int count = Integer.parseInt(parts[1]);
            if (count != 4 && count != 6 && count != 8) {
                throw new AssertionError("Rap line target must be 4, 6 or 8: " + raw);
            }
            if (policy.putIfAbsent(parts[0], count) != null) {
                throw new AssertionError("Duplicate rap line policy mob: " + parts[0]);
            }
        }
        return Map.copyOf(policy);
    }
}
