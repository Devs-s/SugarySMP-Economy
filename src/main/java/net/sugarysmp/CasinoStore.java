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

public final class CasinoStore {
    private final Path file;
    private final Map<UUID, Stats> stats = new HashMap<>();

    public CasinoStore(Path file) {
        this.file = file;
        load();
    }

    public Stats stats(UUID player) {
        return stats.computeIfAbsent(player, ignored -> new Stats());
    }

    public void record(UUID player, double wager, double payout) {
        Stats stats = stats(player);
        stats.games++;
        stats.wagered += wager;
        stats.paidOut += payout;
        if (payout > wager) {
            stats.wins++;
        } else {
            stats.losses++;
        }
        save();
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            stats.forEach((uuid, value) -> properties.setProperty(uuid.toString(), value.serialize()));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP casino stats");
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
                Stats parsed = Stats.parse(properties.getProperty(key));
                if (parsed != null) stats.put(UUID.fromString(key), parsed);
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    public static final class Stats {
        private int games;
        private int wins;
        private int losses;
        private double wagered;
        private double paidOut;

        public int games() {
            return games;
        }

        public int wins() {
            return wins;
        }

        public int losses() {
            return losses;
        }

        public double wagered() {
            return wagered;
        }

        public double paidOut() {
            return paidOut;
        }

        public double profit() {
            return paidOut - wagered;
        }

        private String serialize() {
            return games + ";" + wins + ";" + losses + ";" + wagered + ";" + paidOut;
        }

        private static Stats parse(String value) {
            String[] parts = value == null ? new String[0] : value.split(";");
            if (parts.length < 5) return null;
            Stats stats = new Stats();
            stats.games = Integer.parseInt(parts[0]);
            stats.wins = Integer.parseInt(parts[1]);
            stats.losses = Integer.parseInt(parts[2]);
            stats.wagered = Double.parseDouble(parts[3]);
            stats.paidOut = Double.parseDouble(parts[4]);
            return stats;
        }
    }
}
