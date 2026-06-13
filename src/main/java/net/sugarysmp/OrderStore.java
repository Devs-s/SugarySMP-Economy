package net.sugarysmp;

import net.minecraft.world.item.Item;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

public final class OrderStore {
    private final Path file;
    private final Map<String, Order> orders = new LinkedHashMap<>();

    public OrderStore(Path file) {
        this.file = file;
        load();
    }

    public Order add(UUID owner, String ownerName, Item item, int quantity, double pricePerItem, OrderType type) {
        String id = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Order order = new Order(id, owner, ownerName, InventoryUtil.itemId(item), quantity, 0, pricePerItem, type,
                System.currentTimeMillis());
        orders.put(id, order);
        save();
        return order;
    }

    public Order get(String id) {
        return orders.get(id.toUpperCase());
    }

    public boolean remove(String id) {
        boolean removed = orders.remove(id.toUpperCase()) != null;
        if (removed) save();
        return removed;
    }

    public List<Order> active() {
        orders.entrySet().removeIf(entry -> entry.getValue().complete());
        return orders.values().stream()
                .filter(order -> !order.complete())
                .sorted(Comparator.comparingLong(Order::createdAt).reversed())
                .toList();
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            List<Order> active = active();
            Properties properties = new Properties();
            properties.setProperty("count", Integer.toString(active.size()));
            for (int i = 0; i < active.size(); i++) {
                Order order = active.get(i);
                String prefix = "order." + i + ".";
                properties.setProperty(prefix + "id", order.id());
                properties.setProperty(prefix + "owner", order.owner().toString());
                properties.setProperty(prefix + "ownerName", order.ownerName());
                properties.setProperty(prefix + "itemId", order.itemId());
                properties.setProperty(prefix + "quantity", Integer.toString(order.quantity()));
                properties.setProperty(prefix + "filled", Integer.toString(order.filled()));
                properties.setProperty(prefix + "price", Double.toString(order.pricePerItem()));
                properties.setProperty(prefix + "type", order.type().name());
                properties.setProperty(prefix + "createdAt", Long.toString(order.createdAt()));
            }
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP order data");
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
                String prefix = "order." + i + ".";
                Order order = new Order(
                        properties.getProperty(prefix + "id"),
                        UUID.fromString(properties.getProperty(prefix + "owner")),
                        properties.getProperty(prefix + "ownerName"),
                        properties.getProperty(prefix + "itemId"),
                        Integer.parseInt(properties.getProperty(prefix + "quantity")),
                        Integer.parseInt(properties.getProperty(prefix + "filled")),
                        Double.parseDouble(properties.getProperty(prefix + "price")),
                        OrderType.valueOf(properties.getProperty(prefix + "type")),
                        Long.parseLong(properties.getProperty(prefix + "createdAt"))
                );
                if (!order.complete()) orders.put(order.id(), order);
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    public enum OrderType {
        BUY,
        SELL
    }

    public static final class Order {
        private final String id;
        private final UUID owner;
        private final String ownerName;
        private final String itemId;
        private final int quantity;
        private int filled;
        private final double pricePerItem;
        private final OrderType type;
        private final long createdAt;

        public Order(String id, UUID owner, String ownerName, String itemId, int quantity, int filled,
                     double pricePerItem, OrderType type, long createdAt) {
            this.id = id;
            this.owner = owner;
            this.ownerName = ownerName;
            this.itemId = itemId;
            this.quantity = quantity;
            this.filled = filled;
            this.pricePerItem = pricePerItem;
            this.type = type;
            this.createdAt = createdAt;
        }

        public String id() { return id; }
        public UUID owner() { return owner; }
        public String ownerName() { return ownerName; }
        public String itemId() { return itemId; }
        public int quantity() { return quantity; }
        public int filled() { return filled; }
        public int remaining() { return quantity - filled; }
        public double pricePerItem() { return pricePerItem; }
        public OrderType type() { return type; }
        public long createdAt() { return createdAt; }
        public boolean complete() { return filled >= quantity; }
        public void fill(int amount) { filled += amount; }
    }
}
