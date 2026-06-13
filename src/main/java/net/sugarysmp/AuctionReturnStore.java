package net.sugarysmp;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

public final class AuctionReturnStore {
    private final Path file;
    private final Map<UUID, List<ReturnItem>> returns = new HashMap<>();

    public AuctionReturnStore(Path file) {
        this.file = file;
        load();
    }

    public void add(UUID owner, String itemId, int count) {
        if (count <= 0) return;
        returns.computeIfAbsent(owner, ignored -> new ArrayList<>()).add(new ReturnItem(itemId, count));
        save();
    }

    public int deliver(ServerPlayer player) {
        List<ReturnItem> items = returns.remove(player.getUUID());
        if (items == null || items.isEmpty()) return 0;

        int delivered = 0;
        for (ReturnItem item : items) {
            Item parsed = InventoryUtil.parseItem(item.itemId());
            if (parsed == null) continue;
            InventoryUtil.giveOrDrop(player, parsed, item.count());
            delivered += item.count();
        }
        save();
        return delivered;
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            int index = 0;
            for (Map.Entry<UUID, List<ReturnItem>> entry : returns.entrySet()) {
                for (ReturnItem item : entry.getValue()) {
                    String prefix = "return." + index++ + ".";
                    properties.setProperty(prefix + "owner", entry.getKey().toString());
                    properties.setProperty(prefix + "itemId", item.itemId());
                    properties.setProperty(prefix + "count", Integer.toString(item.count()));
                }
            }
            properties.setProperty("count", Integer.toString(index));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP auction return data");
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
                String prefix = "return." + i + ".";
                UUID owner = UUID.fromString(properties.getProperty(prefix + "owner"));
                String itemId = properties.getProperty(prefix + "itemId");
                int itemCount = Integer.parseInt(properties.getProperty(prefix + "count"));
                returns.computeIfAbsent(owner, ignored -> new ArrayList<>()).add(new ReturnItem(itemId, itemCount));
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    private record ReturnItem(String itemId, int count) {
    }
}
