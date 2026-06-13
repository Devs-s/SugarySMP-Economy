package net.sugarysmp;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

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

public final class HomeStore {
    private final Path file;
    private final Map<UUID, Map<String, Home>> homes = new HashMap<>();

    public HomeStore(Path file) {
        this.file = file;
        load();
    }

    public Map<String, Home> homes(UUID playerId) {
        return new HashMap<>(homes.getOrDefault(playerId, Map.of()));
    }

    public Home get(UUID playerId, String name) {
        return homes.getOrDefault(playerId, Map.of()).get(normalize(name));
    }

    public void set(UUID playerId, String name, Home home) {
        homes.computeIfAbsent(playerId, ignored -> new HashMap<>()).put(normalize(name), home);
        save();
    }

    public boolean remove(UUID playerId, String name) {
        Map<String, Home> playerHomes = homes.get(playerId);
        if (playerHomes == null) return false;
        boolean removed = playerHomes.remove(normalize(name)) != null;
        if (playerHomes.isEmpty()) homes.remove(playerId);
        if (removed) save();
        return removed;
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            homes.forEach((uuid, map) -> map.forEach((name, home) ->
                    properties.setProperty(uuid + "." + name, home.serialize())));
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP homes data");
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
                if (split <= 0 || split >= key.length() - 1) continue;
                UUID uuid = UUID.fromString(key.substring(0, split));
                String name = normalize(key.substring(split + 1));
                Home home = Home.parse(properties.getProperty(key));
                if (home != null) homes.computeIfAbsent(uuid, ignored -> new HashMap<>()).put(name, home);
            }
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }

    public static String normalize(String name) {
        String normalized = name == null || name.isBlank() ? "home" : name.toLowerCase(Locale.ROOT);
        return normalized.replaceAll("[^a-z0-9_-]", "");
    }

    public record Home(String dimension, double x, double y, double z, float yaw, float pitch) {
        public ResourceKey<Level> dimensionKey() {
            Identifier id = Identifier.tryParse(dimension);
            if (id == null) id = Level.OVERWORLD.identifier();
            return ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id);
        }

        public String serialize() {
            return dimension + ";" + x + ";" + y + ";" + z + ";" + yaw + ";" + pitch;
        }

        public static Home parse(String value) {
            String[] parts = value == null ? new String[0] : value.split(";");
            if (parts.length < 6) return null;
            return new Home(parts[0], Double.parseDouble(parts[1]), Double.parseDouble(parts[2]),
                    Double.parseDouble(parts[3]), Float.parseFloat(parts[4]), Float.parseFloat(parts[5]));
        }
    }
}
