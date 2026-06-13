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

public final class LoanStore {
    public static final double MAX_PRINCIPAL = 50_000.0;
    public static final double INTEREST_RATE = 0.10;

    private final Path file;
    private final Map<UUID, Loan> loans = new HashMap<>();

    public LoanStore(Path file) {
        this.file = file;
        load();
    }

    public Loan get(UUID player) {
        return loans.get(player);
    }

    public Loan borrow(UUID player, double principal) {
        Loan loan = new Loan(principal, principal * (1.0 + INTEREST_RATE), System.currentTimeMillis());
        loans.put(player, loan);
        save();
        return loan;
    }

    public RepayResult repay(UUID player, double amount) {
        Loan loan = loans.get(player);
        if (loan == null || amount <= 0.0) return new RepayResult(false, 0.0, 0.0, false);
        double paid = Math.min(amount, loan.remaining());
        double remaining = loan.remaining() - paid;
        if (remaining <= 0.009) {
            loans.remove(player);
            save();
            return new RepayResult(true, paid, 0.0, true);
        }
        loans.put(player, new Loan(loan.principal(), remaining, loan.borrowedAt()));
        save();
        return new RepayResult(true, paid, remaining, false);
    }

    public boolean clear(UUID player) {
        boolean removed = loans.remove(player) != null;
        if (removed) save();
        return removed;
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            loans.forEach((uuid, loan) -> properties.setProperty(uuid.toString(), loan.serialize()));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP loan data");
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
                Loan loan = Loan.parse(properties.getProperty(key));
                if (loan != null) loans.put(UUID.fromString(key), loan);
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    public record Loan(double principal, double remaining, long borrowedAt) {
        private String serialize() {
            return principal + ";" + remaining + ";" + borrowedAt;
        }

        private static Loan parse(String value) {
            String[] parts = value == null ? new String[0] : value.split(";");
            if (parts.length < 3) return null;
            return new Loan(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), Long.parseLong(parts[2]));
        }
    }

    public record RepayResult(boolean paid, double amount, double remaining, boolean complete) {
    }
}
