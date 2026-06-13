package net.sugarysmp;

import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BackManager {
    private static final Map<UUID, HomeStore.Home> BACK_LOCATIONS = new HashMap<>();

    private BackManager() {
    }

    public static void recordDeath(ServerPlayer player) {
        BACK_LOCATIONS.put(player.getUUID(), new HomeStore.Home(player.level().dimension().identifier().toString(),
                player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
    }

    public static HomeStore.Home get(ServerPlayer player) {
        return BACK_LOCATIONS.get(player.getUUID());
    }
}
