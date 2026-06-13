package net.sugarysmp;

import net.minecraft.world.item.Item;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

public final class AuctionStore {
    public static final UUID SERVER_SELLER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    public static final String SERVER_SELLER_NAME = "Server Shop";
    private static final long DEFAULT_DURATION_MILLIS = 3L * 24L * 60L * 60L * 1000L;
    private final Path file;
    private final Map<String, Listing> listings = new LinkedHashMap<>();

    public AuctionStore(Path file) {
        this.file = file;
        load();
    }

    public Listing add(UUID seller, String sellerName, Item item, int count, double price) {
        String id = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Listing listing = new Listing(id, seller, sellerName, InventoryUtil.itemId(item), count, price,
                System.currentTimeMillis(), System.currentTimeMillis() + DEFAULT_DURATION_MILLIS);
        listings.put(id, listing);
        save();
        return listing;
    }

    public Listing addServerListing(Item item, int count, double price) {
        return add(SERVER_SELLER, SERVER_SELLER_NAME, item, count, price);
    }

    public static boolean isServerListing(Listing listing) {
        return listing != null && SERVER_SELLER.equals(listing.seller());
    }

    public Listing get(String id) {
        Listing listing = listings.get(id.toUpperCase());
        return listing != null && !listing.expired() ? listing : null;
    }

    public boolean remove(String id) {
        boolean removed = listings.remove(id.toUpperCase()) != null;
        if (removed) save();
        return removed;
    }

    public List<Listing> active() {
        return listings.values().stream()
                .filter(listing -> !listing.expired())
                .sorted(Comparator.comparingLong(Listing::listedAt).reversed())
                .toList();
    }

    public List<Listing> removeExpired() {
        List<Listing> expired = new ArrayList<>();
        listings.entrySet().removeIf(entry -> {
            if (!entry.getValue().expired()) return false;
            expired.add(entry.getValue());
            return true;
        });
        if (!expired.isEmpty()) save();
        return expired;
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            List<Listing> saved = new ArrayList<>(listings.values());
            properties.setProperty("count", Integer.toString(saved.size()));
            for (int i = 0; i < saved.size(); i++) {
                Listing listing = saved.get(i);
                String prefix = "listing." + i + ".";
                properties.setProperty(prefix + "id", listing.id());
                properties.setProperty(prefix + "seller", listing.seller().toString());
                properties.setProperty(prefix + "sellerName", listing.sellerName());
                properties.setProperty(prefix + "itemId", listing.itemId());
                properties.setProperty(prefix + "count", Integer.toString(listing.count()));
                properties.setProperty(prefix + "price", Double.toString(listing.price()));
                properties.setProperty(prefix + "listedAt", Long.toString(listing.listedAt()));
                properties.setProperty(prefix + "expiresAt", Long.toString(listing.expiresAt()));
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP auction data");
            }
        } catch (IOException ignored) {
        }
    }

    private void load() {
        if (!Files.exists(file)) return;
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
            int count = Integer.parseInt(properties.getProperty("count", "0"));
            for (int i = 0; i < count; i++) {
                String prefix = "listing." + i + ".";
                Listing listing = new Listing(
                        properties.getProperty(prefix + "id"),
                        UUID.fromString(properties.getProperty(prefix + "seller")),
                        properties.getProperty(prefix + "sellerName"),
                        properties.getProperty(prefix + "itemId"),
                        Integer.parseInt(properties.getProperty(prefix + "count")),
                        Double.parseDouble(properties.getProperty(prefix + "price")),
                        Long.parseLong(properties.getProperty(prefix + "listedAt")),
                        Long.parseLong(properties.getProperty(prefix + "expiresAt"))
                );
                listings.put(listing.id(), listing);
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    public record Listing(String id, UUID seller, String sellerName, String itemId, int count, double price,
                          long listedAt, long expiresAt) {
        public boolean expired() {
            return System.currentTimeMillis() > expiresAt;
        }
    }
}
