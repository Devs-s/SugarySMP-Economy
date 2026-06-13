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

public final class BankStore {
    public static final long INTEREST_COOLDOWN_MILLIS = 24L * 60L * 60L * 1000L;
    public static final double INTEREST_RATE = 0.01;
    public static final double MAX_INTEREST = 250_000.0;

    private final Path file;
    private final Map<UUID, Double> balances = new HashMap<>();
    private final Map<UUID, Long> lastInterest = new HashMap<>();

    public BankStore(Path file) {
        this.file = file;
        load();
    }

    public double balance(UUID player) {
        return balances.getOrDefault(player, 0.0);
    }

    public Map<UUID, Double> balances() {
        return new HashMap<>(balances);
    }

    public boolean deposit(UUID player, double amount) {
        if (amount <= 0.0) return false;
        balances.put(player, balance(player) + amount);
        save();
        return true;
    }

    public boolean withdraw(UUID player, double amount) {
        if (amount <= 0.0 || balance(player) < amount) return false;
        balances.put(player, balance(player) - amount);
        save();
        return true;
    }

    public InterestResult claimInterest(UUID player, long now) {
        long last = lastInterest.getOrDefault(player, 0L);
        long remaining = (last + INTEREST_COOLDOWN_MILLIS) - now;
        if (remaining > 0L) {
            return new InterestResult(false, 0.0, remaining);
        }
        double reward = Math.min(MAX_INTEREST, balance(player) * INTEREST_RATE);
        if (reward <= 0.0) {
            lastInterest.put(player, now);
            save();
            return new InterestResult(true, 0.0, 0L);
        }
        balances.put(player, balance(player) + reward);
        lastInterest.put(player, now);
        save();
        return new InterestResult(true, reward, 0L);
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            balances.forEach((uuid, balance) -> properties.setProperty(uuid + ".balance", Double.toString(balance)));
            lastInterest.forEach((uuid, time) -> properties.setProperty(uuid + ".lastInterest", Long.toString(time)));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP bank data");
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
                int split = key.indexOf('.');
                if (split <= 0) continue;
                UUID uuid = UUID.fromString(key.substring(0, split));
                String type = key.substring(split + 1);
                if ("balance".equals(type)) {
                    balances.put(uuid, Math.max(0.0, Double.parseDouble(properties.getProperty(key))));
                } else if ("lastInterest".equals(type)) {
                    lastInterest.put(uuid, Long.parseLong(properties.getProperty(key)));
                }
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    public record InterestResult(boolean ready, double reward, long remainingMillis) {
    }
}
