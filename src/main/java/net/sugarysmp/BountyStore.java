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

public final class BountyStore {
    private final Path file;
    private final Map<UUID, Double> bounties = new HashMap<>();

    public BountyStore(Path file) {
        this.file = file;
        load();
    }

    public double bounty(UUID playerId) {
        return bounties.getOrDefault(playerId, 0.0);
    }

    public Map<UUID, Double> bounties() {
        return new HashMap<>(bounties);
    }

    public void add(UUID playerId, double amount) {
        if (amount <= 0) return;
        bounties.put(playerId, bounty(playerId) + amount);
        save();
    }

    public double claim(UUID playerId) {
        double amount = bounty(playerId);
        bounties.remove(playerId);
        save();
        return amount;
    }

    public void clear(UUID playerId) {
        bounties.remove(playerId);
        save();
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            bounties.forEach((uuid, amount) -> properties.setProperty(uuid.toString(), Double.toString(amount)));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP bounty data");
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
                double amount = Double.parseDouble(properties.getProperty(key));
                if (amount > 0.0) bounties.put(UUID.fromString(key), amount);
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }
}
