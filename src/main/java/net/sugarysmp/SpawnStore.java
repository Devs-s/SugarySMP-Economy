package net.sugarysmp;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class SpawnStore {
    private final Path file;
    private HomeStore.Home spawn;

    public SpawnStore(Path file) {
        this.file = file;
        load();
    }

    public HomeStore.Home spawn() {
        return spawn;
    }

    public void set(HomeStore.Home spawn) {
        this.spawn = spawn;
        save();
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            Properties properties = new Properties();
            if (spawn != null) properties.setProperty("spawn", spawn.serialize());
            try (OutputStream out = Files.newOutputStream(file)) {
                properties.store(out, "SugarySMP spawn data");
            }
        } catch (IOException ignored) {
        }
    }

    private void load() {
        if (!Files.exists(file)) return;
        Properties properties = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            properties.load(in);
            spawn = HomeStore.Home.parse(properties.getProperty("spawn"));
        } catch (IOException | IllegalArgumentException ignored) {
        }
    }
}
