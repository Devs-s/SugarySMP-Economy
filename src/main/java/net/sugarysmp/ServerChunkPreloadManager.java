package net.sugarysmp;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public final class ServerChunkPreloadManager {
    public static final int TARGET_CHUNKS = 9_765_625;
    private static final int CHUNKS_PER_TICK_CALL = 100;
    private static final Queue<TargetChunk> QUEUE = new ArrayDeque<>();
    private static int totalQueued;
    private static int loaded;
    private static boolean running;

    private ServerChunkPreloadManager() {
    }

    public static StartResult startFromIndex(MinecraftServer server, int maxChunks) {
        Map<String, List<ChunkPos>> indexed = ServerChunkIndex.loadIndexedChunks(server);
        QUEUE.clear();
        loaded = 0;
        totalQueued = 0;
        int remaining = maxChunks;
        for (Map.Entry<String, List<ChunkPos>> entry : indexed.entrySet()) {
            if (remaining <= 0) break;
            for (ChunkPos pos : entry.getValue()) {
                if (remaining <= 0) break;
                QUEUE.add(new TargetChunk(entry.getKey(), pos.x, pos.z));
                totalQueued++;
                remaining--;
            }
        }
        running = !QUEUE.isEmpty();
        return new StartResult(running, totalQueued, indexed.values().stream().mapToInt(List::size).sum());
    }

    public static void tick(MinecraftServer server) {
        if (!running) return;
        int processed = 0;
        while (processed < CHUNKS_PER_TICK_CALL && !QUEUE.isEmpty()) {
            TargetChunk target = QUEUE.poll();
            ServerLevel level = ServerChunkIndex.serverLevel(server, target.dimension());
            if (level != null) {
                level.getChunk(target.x(), target.z());
                loaded++;
            }
            processed++;
        }
        if (QUEUE.isEmpty()) {
            running = false;
        }
    }

    public static void stop() {
        running = false;
        QUEUE.clear();
    }

    public static Status status() {
        return new Status(running, totalQueued, loaded, QUEUE.size());
    }

    public record StartResult(boolean started, int queuedChunks, int indexedChunks) {
    }

    public record Status(boolean running, int totalQueued, int loaded, int remaining) {
    }

    private record TargetChunk(String dimension, int x, int z) {
    }
}
