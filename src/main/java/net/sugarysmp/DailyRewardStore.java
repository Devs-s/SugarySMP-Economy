package net.sugarysmp;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

public final class DailyRewardStore {
    private static final long DAY_MILLIS = 86_400_000L;
    private static final double BASE_REWARD = 5_000.0;
    private static final double STREAK_BONUS = 1_000.0;
    private static final int MAX_STREAK_BONUS_DAYS = 30;

    private final Path file;
    private final Map<UUID, ClaimData> claims = new HashMap<>();

    public DailyRewardStore(Path file) {
        this.file = file;
        load();
    }

    public Result claim(UUID playerId, long now) {
        ClaimData old = claims.getOrDefault(playerId, new ClaimData(0L, 0));
        long elapsed = now - old.lastClaimMillis();
        if (elapsed >= 0 && elapsed < DAY_MILLIS) {
            return Result.notReady(DAY_MILLIS - elapsed);
        }

        int streak = elapsed <= DAY_MILLIS * 2L ? old.streak() + 1 : 1;
        double reward = BASE_REWARD + Math.min(streak - 1, MAX_STREAK_BONUS_DAYS) * STREAK_BONUS;
        claims.put(playerId, new ClaimData(now, streak));
        save();
        return Result.ready(reward, streak);
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            claims.forEach((uuid, data) -> properties.setProperty(uuid.toString(),
                    data.lastClaimMillis() + "," + data.streak()));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP daily reward data");
            }
        } catch (IOException ignored) {
        }
    }

    private void load() {
        if (!Files.exists(file)) return;
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
            for (String key : properties.stringPropertyNames()) {
                String[] parts = properties.getProperty(key, "").split(",");
                if (parts.length < 2) continue;
                claims.put(UUID.fromString(key), new ClaimData(Long.parseLong(parts[0]), Integer.parseInt(parts[1])));
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    private record ClaimData(long lastClaimMillis, int streak) {
    }

    public record Result(boolean ready, double reward, int streak, long remainingMillis) {
        private static Result ready(double reward, int streak) {
            return new Result(true, reward, streak, 0L);
        }

        private static Result notReady(long remainingMillis) {
            return new Result(false, 0.0, 0, remainingMillis);
        }
    }
}
