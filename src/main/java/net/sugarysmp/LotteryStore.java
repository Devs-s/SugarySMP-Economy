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
import java.util.concurrent.ThreadLocalRandom;

public final class LotteryStore {
    public static final double TICKET_PRICE = 10_000.0;
    private static final double STARTING_POT = 50_000.0;

    private final Path file;
    private final Map<UUID, Integer> tickets = new HashMap<>();
    private double pot = STARTING_POT;
    private UUID lastWinner;
    private double lastPrize;

    public LotteryStore(Path file) {
        this.file = file;
        load();
    }

    public double pot() {
        return pot;
    }

    public UUID lastWinner() {
        return lastWinner;
    }

    public double lastPrize() {
        return lastPrize;
    }

    public int tickets(UUID player) {
        return tickets.getOrDefault(player, 0);
    }

    public Map<UUID, Integer> tickets() {
        return new HashMap<>(tickets);
    }

    public int totalTickets() {
        return tickets.values().stream().mapToInt(Integer::intValue).sum();
    }

    public void buy(UUID player, int count) {
        tickets.put(player, tickets(player) + count);
        pot += count * TICKET_PRICE;
        save();
    }

    public DrawResult draw() {
        int totalTickets = totalTickets();
        if (totalTickets <= 0) return new DrawResult(false, null, 0.0, 0);
        int winningTicket = ThreadLocalRandom.current().nextInt(totalTickets);
        int cursor = 0;
        UUID winner = null;
        for (Map.Entry<UUID, Integer> entry : tickets.entrySet()) {
            cursor += entry.getValue();
            if (winningTicket < cursor) {
                winner = entry.getKey();
                break;
            }
        }
        double prize = pot;
        lastWinner = winner;
        lastPrize = prize;
        tickets.clear();
        pot = STARTING_POT;
        save();
        return new DrawResult(true, winner, prize, totalTickets);
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            properties.setProperty("pot", Double.toString(pot));
            if (lastWinner != null) properties.setProperty("lastWinner", lastWinner.toString());
            properties.setProperty("lastPrize", Double.toString(lastPrize));
            tickets.forEach((uuid, count) -> properties.setProperty("ticket." + uuid, Integer.toString(count)));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP lottery data");
            }
        } catch (IOException ignored) {
        }
    }

    private void load() {
        if (!Files.exists(file)) return;
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
            pot = Double.parseDouble(properties.getProperty("pot", Double.toString(STARTING_POT)));
            String winner = properties.getProperty("lastWinner");
            if (winner != null && !winner.isBlank()) lastWinner = UUID.fromString(winner);
            lastPrize = Double.parseDouble(properties.getProperty("lastPrize", "0.0"));
            for (String key : properties.stringPropertyNames()) {
                if (!key.startsWith("ticket.")) continue;
                UUID uuid = UUID.fromString(key.substring("ticket.".length()));
                int count = Integer.parseInt(properties.getProperty(key));
                if (count > 0) tickets.put(uuid, count);
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    public record DrawResult(boolean drawn, UUID winner, double prize, int totalTickets) {
    }
}
