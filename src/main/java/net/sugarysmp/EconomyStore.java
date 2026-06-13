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

public final class EconomyStore {
    private static final double STARTING_BALANCE = 1000.0;
    private static final CompactScale[] COMPACT_SCALES = {
            new CompactScale(303, "Ce"),
            new CompactScale(100, "Gg"),
            new CompactScale(63, "Vg"),
            new CompactScale(60, "NvD"),
            new CompactScale(57, "OcD"),
            new CompactScale(54, "SpD"),
            new CompactScale(51, "SxD"),
            new CompactScale(48, "QiD"),
            new CompactScale(45, "QaD"),
            new CompactScale(42, "Td"),
            new CompactScale(39, "Dd"),
            new CompactScale(36, "Ud"),
            new CompactScale(33, "Dc"),
            new CompactScale(30, "No"),
            new CompactScale(27, "Oc"),
            new CompactScale(24, "Sp"),
            new CompactScale(21, "Sx"),
            new CompactScale(18, "Qi"),
            new CompactScale(15, "Qa"),
            new CompactScale(12, "T"),
            new CompactScale(9, "B"),
            new CompactScale(6, "M"),
            new CompactScale(3, "K")
    };
    private final Path file;
    private final Map<UUID, Double> balances = new HashMap<>();

    public EconomyStore(Path file) {
        this.file = file;
        load();
    }

    public double balance(UUID uuid) {
        return balances.getOrDefault(uuid, STARTING_BALANCE);
    }

    public Map<UUID, Double> balances() {
        return new HashMap<>(balances);
    }

    public boolean has(UUID uuid, double amount) {
        return balance(uuid) >= amount;
    }

    public void set(UUID uuid, double amount) {
        balances.put(uuid, Math.max(0, amount));
        save();
    }

    public boolean deposit(UUID uuid, double amount) {
        if (amount <= 0) return false;
        balances.put(uuid, balance(uuid) + amount);
        save();
        return true;
    }

    public boolean withdraw(UUID uuid, double amount) {
        if (amount <= 0 || balance(uuid) < amount) return false;
        balances.put(uuid, balance(uuid) - amount);
        save();
        return true;
    }

    public String format(double amount) {
        return formatCompact(amount);
    }

    public static String formatCompact(double amount) {
        if (Double.isInfinite(amount)) {
            return amount < 0.0 ? "-$1GgP+" : "$1GgP+";
        }
        if (Double.isNaN(amount)) {
            return "$0";
        }

        double abs = Math.abs(amount);
        if (abs < 1000.0) {
            return "$" + trim(String.format(Locale.ROOT, "%.2f", amount));
        }

        for (CompactScale scale : COMPACT_SCALES) {
            if (abs >= scale.value()) {
                double value = amount / scale.value();
                String pattern = Math.abs(value) < 10.0 ? "%.2f" : Math.abs(value) < 100.0 ? "%.1f" : "%.0f";
                return "$" + trim(String.format(Locale.ROOT, pattern, value)) + scale.suffix();
            }
        }

        return "$" + trim(String.format(Locale.ROOT, "%.2f", amount));
    }

    private static String trim(String value) {
        if (value.indexOf('.') < 0) return value;
        while (value.endsWith("0")) {
            value = value.substring(0, value.length() - 1);
        }
        if (value.endsWith(".")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private record CompactScale(int exponent, String suffix) {
        private double value() {
            return Math.pow(10.0, exponent);
        }
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            balances.forEach((uuid, balance) -> properties.setProperty(uuid.toString(), Double.toString(balance)));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP economy data");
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
                balances.put(UUID.fromString(key), Double.parseDouble(properties.getProperty(key)));
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }
}
