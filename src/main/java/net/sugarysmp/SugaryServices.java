package net.sugarysmp;

import net.minecraft.server.MinecraftServer;

public final class SugaryServices {
    private static SugaryData data;

    private SugaryServices() {
    }

    public static SugaryData data(MinecraftServer server) {
        if (data == null || data.server() != server) {
            data = new SugaryData(server);
        }
        return data;
    }

    public static void saveAll() {
        if (data != null) {
            data.saveAll();
        }
    }
}
