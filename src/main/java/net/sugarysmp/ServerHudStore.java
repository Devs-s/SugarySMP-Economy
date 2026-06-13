package net.sugarysmp;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

public final class ServerHudStore {
    private final Path file;
    private final Set<UUID> disabled = new HashSet<>();

    public ServerHudStore(Path file) {
        this.file = file;
        load();
    }

    public boolean enabled(UUID uuid) {
        return !disabled.contains(uuid);
    }

    public void setEnabled(UUID uuid, boolean enabled) {
        if (enabled) {
            disabled.remove(uuid);
        } else {
            disabled.add(uuid);
        }
        save();
    }

    public boolean toggle(UUID uuid) {
        boolean enabled = !enabled(uuid);
        setEnabled(uuid, enabled);
        return enabled;
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            StringBuilder builder = new StringBuilder();
            for (UUID uuid : disabled) {
                if (!builder.isEmpty()) builder.append(',');
                builder.append(uuid);
            }
            properties.setProperty("disabled", builder.toString());
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP server-side HUD settings");
            }
        } catch (IOException ignored) {
        }
    }

    private void load() {
        if (!Files.exists(file)) return;
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
            String value = properties.getProperty("disabled", "");
            for (String part : value.split(",")) {
                String trimmed = part.trim();
                if (trimmed.isEmpty()) continue;
                try {
                    disabled.add(UUID.fromString(trimmed));
                } catch (IllegalArgumentException ignored) {
                }
            }
        } catch (IOException ignored) {
        }
    }
}
