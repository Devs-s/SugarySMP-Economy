package net.sugarysmp;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class AfkManager {
    private static final Set<UUID> AFK = new HashSet<>();
    private static int lastRewardMinute = -1;

    private AfkManager() {
    }

    public static boolean toggle(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (!AFK.add(uuid)) {
            AFK.remove(uuid);
            return false;
        }
        return true;
    }

    public static boolean isAfk(UUID uuid) {
        return AFK.contains(uuid);
    }

    public static void tick(MinecraftServer server) {
        int minute = server.getTickCount() / (20 * 60);
        if (minute == lastRewardMinute) return;
        lastRewardMinute = minute;
        if (minute <= 0) return;

        SugaryData data = SugaryServices.data(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!AFK.contains(player.getUUID())) continue;
            data.shards().deposit(player.getUUID(), 1);
            BalanceHudSync.sync(player);
            player.sendSystemMessage(Component.literal("[Sugary] AFK reward: +1 shard.")
                    .withStyle(ChatFormatting.AQUA));
        }
    }
}
