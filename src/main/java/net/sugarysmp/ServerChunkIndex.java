package net.sugarysmp;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ServerChunkIndex {
    private static final String MAGIC = "SUGARY_SERVER_CHUNKS";
    private static final int VERSION = 1;
    private static final Pattern REGION_FILE = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");

    private ServerChunkIndex() {
    }

    public static ScanReport scanAndSave(MinecraftServer server) {
        Path root = server.getWorldPath(LevelResource.ROOT);
        Path output = outputFile(server);
        Map<String, List<ChunkPos>> chunksByDimension = new HashMap<>();

        for (ServerLevel level : server.getAllLevels()) {
            String dimension = level.dimension().identifier().toString();
            Path regionFolder = regionFolder(root, dimension);
            List<ChunkPos> chunks = scanRegionFolder(regionFolder);
            chunksByDimension.put(dimension, chunks);
        }

        int totalChunks = chunksByDimension.values().stream().mapToInt(List::size).sum();
        save(output, chunksByDimension);
        return new ScanReport(output, chunksByDimension.size(), totalChunks);
    }

    public static LoadReport preload(MinecraftServer server, int maxChunks) {
        Map<String, List<ChunkPos>> chunksByDimension = loadIndexedChunks(server);
        int loaded = 0;
        int dimensions = 0;
        for (Map.Entry<String, List<ChunkPos>> entry : chunksByDimension.entrySet()) {
            if (loaded >= maxChunks) break;
            ServerLevel level = level(server, entry.getKey());
            if (level == null) continue;
            dimensions++;
            for (ChunkPos pos : entry.getValue()) {
                if (loaded >= maxChunks) break;
                level.getChunk(pos.x, pos.z);
                loaded++;
            }
        }
        return new LoadReport(chunksByDimension.values().stream().mapToInt(List::size).sum(), loaded, dimensions);
    }

    public static Map<String, List<ChunkPos>> loadIndexedChunks(MinecraftServer server) {
        return load(outputFile(server));
    }

    public static ExportReport exportChunkDatFiles(MinecraftServer server, int maxFiles) {
        Map<String, List<ChunkPos>> chunksByDimension = loadIndexedChunks(server);
        Path root = server.getWorldPath(LevelResource.ROOT).resolve("sugarysmp").resolve("chunks");
        int written = 0;
        try {
            Files.createDirectories(root);
        } catch (IOException ignored) {
        }
        for (Map.Entry<String, List<ChunkPos>> entry : chunksByDimension.entrySet()) {
            if (written >= maxFiles) break;
            for (ChunkPos pos : entry.getValue()) {
                if (written >= maxFiles) break;
                int folderNumber = (written / 1000) + 1;
                Path folder = root.resolve(Integer.toString(folderNumber));
                try {
                    Files.createDirectories(folder);
                } catch (IOException ignored) {
                }
                Path file = folder.resolve("chunk_" + pos.x + "_" + pos.z + ".dat");
                try (OutputStream raw = Files.newOutputStream(file);
                     DataOutputStream out = new DataOutputStream(raw)) {
                    out.writeUTF("SUGARY_CHUNK");
                    out.writeInt(VERSION);
                    out.writeUTF(entry.getKey());
                    out.writeInt(pos.x);
                    out.writeInt(pos.z);
                    out.writeLong(System.currentTimeMillis());
                    written++;
                } catch (IOException ignored) {
                }
            }
        }
        return new ExportReport(root, written, chunksByDimension.values().stream().mapToInt(List::size).sum());
    }

    public static Status status(MinecraftServer server) {
        Path file = outputFile(server);
        if (!Files.exists(file)) return new Status(file, false, 0, 0, 0L);
        Map<String, List<ChunkPos>> chunksByDimension = load(file);
        int chunks = chunksByDimension.values().stream().mapToInt(List::size).sum();
        long modified = 0L;
        try {
            modified = Files.getLastModifiedTime(file).toMillis();
        } catch (IOException ignored) {
        }
        return new Status(file, true, chunksByDimension.size(), chunks, modified);
    }

    private static Path outputFile(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("sugarysmp").resolve("server_chunks.dat");
    }

    private static Path regionFolder(Path root, String dimension) {
        if ("minecraft:overworld".equals(dimension)) {
            return root.resolve("region");
        }
        if ("minecraft:the_nether".equals(dimension)) {
            return root.resolve("DIM-1").resolve("region");
        }
        if ("minecraft:the_end".equals(dimension)) {
            return root.resolve("DIM1").resolve("region");
        }
        String[] parts = dimension.split(":", 2);
        if (parts.length == 2) {
            return root.resolve("dimensions").resolve(parts[0]).resolve(parts[1]).resolve("region");
        }
        return root.resolve("dimensions").resolve(dimension).resolve("region");
    }

    private static List<ChunkPos> scanRegionFolder(Path folder) {
        List<ChunkPos> chunks = new ArrayList<>();
        if (!Files.isDirectory(folder)) return chunks;
        try (var stream = Files.list(folder)) {
            for (Path file : stream.sorted(Comparator.comparing(Path::toString)).toList()) {
                Matcher matcher = REGION_FILE.matcher(file.getFileName().toString());
                if (!matcher.matches()) continue;
                int regionX = Integer.parseInt(matcher.group(1));
                int regionZ = Integer.parseInt(matcher.group(2));
                readRegionChunks(file, regionX, regionZ, chunks);
            }
        } catch (IOException ignored) {
        }
        return chunks;
    }

    private static void readRegionChunks(Path file, int regionX, int regionZ, List<ChunkPos> chunks) {
        byte[] header = new byte[4096];
        try (InputStream in = Files.newInputStream(file)) {
            int read = in.readNBytes(header, 0, header.length);
            if (read < header.length) return;
            for (int index = 0; index < 1024; index++) {
                int base = index * 4;
                int offset = ((header[base] & 0xFF) << 16)
                        | ((header[base + 1] & 0xFF) << 8)
                        | (header[base + 2] & 0xFF);
                int sectors = header[base + 3] & 0xFF;
                if (offset <= 0 || sectors <= 0) continue;
                int chunkX = regionX * 32 + (index & 31);
                int chunkZ = regionZ * 32 + (index >> 5);
                chunks.add(new ChunkPos(chunkX, chunkZ));
            }
        } catch (IOException ignored) {
        }
    }

    private static void save(Path file, Map<String, List<ChunkPos>> chunksByDimension) {
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream raw = Files.newOutputStream(file);
                 DataOutputStream out = new DataOutputStream(raw)) {
                out.writeUTF(MAGIC);
                out.writeInt(VERSION);
                out.writeLong(System.currentTimeMillis());
                out.writeInt(chunksByDimension.size());
                for (Map.Entry<String, List<ChunkPos>> entry : chunksByDimension.entrySet()) {
                    out.writeUTF(entry.getKey());
                    out.writeInt(entry.getValue().size());
                    for (ChunkPos pos : entry.getValue()) {
                        out.writeInt(pos.x);
                        out.writeInt(pos.z);
                    }
                }
            }
        } catch (IOException ignored) {
        }
    }

    private static Map<String, List<ChunkPos>> load(Path file) {
        Map<String, List<ChunkPos>> chunksByDimension = new HashMap<>();
        if (!Files.exists(file)) return chunksByDimension;
        try (InputStream raw = Files.newInputStream(file);
             DataInputStream in = new DataInputStream(raw)) {
            if (!MAGIC.equals(in.readUTF())) return chunksByDimension;
            int version = in.readInt();
            if (version != VERSION) return chunksByDimension;
            in.readLong();
            int dimensions = in.readInt();
            for (int d = 0; d < dimensions; d++) {
                String dimension = in.readUTF();
                int count = in.readInt();
                List<ChunkPos> chunks = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    chunks.add(new ChunkPos(in.readInt(), in.readInt()));
                }
                chunksByDimension.put(dimension, chunks);
            }
        } catch (IOException ignored) {
        }
        return chunksByDimension;
    }

    private static ServerLevel level(MinecraftServer server, String dimension) {
        Identifier id = Identifier.tryParse(dimension);
        if (id == null) return null;
        return server.getLevel(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id));
    }

    public static ServerLevel serverLevel(MinecraftServer server, String dimension) {
        return level(server, dimension);
    }

    public record ScanReport(Path file, int dimensions, int chunks) {
    }

    public record LoadReport(int indexedChunks, int loadedChunks, int dimensions) {
    }

    public record Status(Path file, boolean exists, int dimensions, int chunks, long modifiedMillis) {
    }

    public record ExportReport(Path folder, int filesWritten, int indexedChunks) {
    }
}
