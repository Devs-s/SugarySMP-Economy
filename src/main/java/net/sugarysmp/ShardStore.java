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

public final class ShardStore {
    private final Path file;
    private final Map<UUID, Integer> shards = new HashMap<>();

    public ShardStore(Path file) {
        this.file = file;
        load();
    }

    public int balance(UUID uuid) {
        return shards.getOrDefault(uuid, 0);
    }

    public Map<UUID, Integer> balances() {
        return new HashMap<>(shards);
    }

    public void set(UUID uuid, int amount) {
        shards.put(uuid, Math.max(0, amount));
        save();
    }

    public boolean deposit(UUID uuid, int amount) {
        if (amount <= 0) return false;
        shards.put(uuid, balance(uuid) + amount);
        save();
        return true;
    }

    public boolean withdraw(UUID uuid, int amount) {
        if (amount <= 0 || balance(uuid) < amount) return false;
        shards.put(uuid, balance(uuid) - amount);
        save();
        return true;
    }

    public String format(int amount) {
        return amount + " shards";
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            shards.forEach((uuid, amount) -> properties.setProperty(uuid.toString(), Integer.toString(amount)));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP shard data");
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
                shards.put(UUID.fromString(key), Integer.parseInt(properties.getProperty(key)));
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }
}
