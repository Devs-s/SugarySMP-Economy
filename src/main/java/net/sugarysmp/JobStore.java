package net.sugarysmp;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

public final class JobStore {
    public static final long WORK_COOLDOWN_MILLIS = 10L * 60L * 1000L;
    private final Path file;
    private final Map<UUID, PlayerJob> jobs = new HashMap<>();

    public JobStore(Path file) {
        this.file = file;
        load();
    }

    public PlayerJob get(UUID player) {
        return jobs.get(player);
    }

    public PlayerJob join(UUID player, JobType type) {
        PlayerJob job = new PlayerJob(type, 0L, 0.0);
        jobs.put(player, job);
        save();
        return job;
    }

    public boolean leave(UUID player) {
        boolean removed = jobs.remove(player) != null;
        if (removed) save();
        return removed;
    }

    public WorkResult work(UUID player, long now) {
        PlayerJob job = jobs.get(player);
        if (job == null) return new WorkResult(false, 0.0, 0L, null);
        long remaining = (job.lastWorkMillis + WORK_COOLDOWN_MILLIS) - now;
        if (remaining > 0L) return new WorkResult(false, 0.0, remaining, job.type);
        double reward = job.type.reward();
        jobs.put(player, new PlayerJob(job.type, now, job.totalEarned + reward));
        save();
        return new WorkResult(true, reward, 0L, job.type);
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            jobs.forEach((uuid, job) -> properties.setProperty(uuid.toString(), job.serialize()));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP job data");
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
                PlayerJob job = PlayerJob.parse(properties.getProperty(key));
                if (job != null) jobs.put(UUID.fromString(key), job);
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    public enum JobType {
        MINER(7_500.0, "Mine ores and stone"),
        FARMER(5_500.0, "Grow food and crops"),
        HUNTER(6_500.0, "Fight mobs and collect drops"),
        LOGGER(5_000.0, "Cut trees and gather wood"),
        FISHER(4_500.0, "Fish and gather ocean loot"),
        TRADER(6_000.0, "Trade and move goods");

        private final double reward;
        private final String description;

        JobType(double reward, String description) {
            this.reward = reward;
            this.description = description;
        }

        public double reward() {
            return reward;
        }

        public String description() {
            return description;
        }

        public static JobType parse(String input) {
            if (input == null) return null;
            try {
                return valueOf(input.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignored) {
                return null;
            }
        }
    }

    public record WorkResult(boolean ready, double reward, long remainingMillis, JobType type) {
    }

    public record PlayerJob(JobType type, long lastWorkMillis, double totalEarned) {
        private String serialize() {
            return type.name() + ";" + lastWorkMillis + ";" + totalEarned;
        }

        private static PlayerJob parse(String value) {
            String[] parts = value == null ? new String[0] : value.split(";");
            if (parts.length < 3) return null;
            JobType type = JobType.parse(parts[0]);
            if (type == null) return null;
            return new PlayerJob(type, Long.parseLong(parts[1]), Double.parseDouble(parts[2]));
        }
    }
}
