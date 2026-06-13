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

public final class SellBoosterStore {
    private final Path file;
    private final Map<UUID, Boost> boosts = new HashMap<>();

    public SellBoosterStore(Path file) {
        this.file = file;
        load();
    }

    public Boost boost(UUID player) {
        Boost boost = boosts.get(player);
        if (boost == null) return Boost.NONE;
        if (boost.expired(System.currentTimeMillis())) {
            boosts.remove(player);
            save();
            return Boost.NONE;
        }
        return boost;
    }

    public double multiplier(UUID player) {
        return boost(player).multiplier();
    }

    public void activate(UUID player, double multiplier, long durationMillis) {
        long now = System.currentTimeMillis();
        Boost current = boost(player);
        long expiresAt = Math.max(now, current.expiresAt()) + durationMillis;
        double bestMultiplier = Math.max(current.multiplier(), multiplier);
        boosts.put(player, new Boost(bestMultiplier, expiresAt));
        save();
    }

    public void clear(UUID player) {
        boosts.remove(player);
        save();
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            long now = System.currentTimeMillis();
            boosts.entrySet().removeIf(entry -> entry.getValue().expired(now));
            boosts.forEach((uuid, boost) -> properties.setProperty(uuid.toString(),
                    boost.multiplier() + ";" + boost.expiresAt()));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP sell booster data");
            }
        } catch (IOException ignored) {
        }
    }

    private void load() {
        if (!Files.exists(file)) return;
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
            long now = System.currentTimeMillis();
            for (String key : properties.stringPropertyNames()) {
                String[] parts = properties.getProperty(key, "").split(";");
                if (parts.length < 2) continue;
                Boost boost = new Boost(Double.parseDouble(parts[0]), Long.parseLong(parts[1]));
                if (!boost.expired(now)) boosts.put(UUID.fromString(key), boost);
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    public record Boost(double multiplier, long expiresAt) {
        public static final Boost NONE = new Boost(1.0, 0L);

        public boolean active() {
            return multiplier > 1.0 && !expired(System.currentTimeMillis());
        }

        private boolean expired(long now) {
            return expiresAt <= now;
        }

        public long remainingMillis() {
            return Math.max(0L, expiresAt - System.currentTimeMillis());
        }
    }
}
