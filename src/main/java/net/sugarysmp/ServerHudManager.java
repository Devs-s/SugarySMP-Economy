package net.sugarysmp;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

public final class ServerHudManager {
    private ServerHudManager() {
    }

    public static void tick(MinecraftServer server) {
        SugaryData data = SugaryServices.data(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!data.serverHud().enabled(player.getUUID())) continue;

            double money = data.economy().balance(player.getUUID());
            int shards = data.shards().balance(player.getUUID());
            int seconds = player.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) / 20;
            player.displayClientMessage(
                    Component.literal(player.getName().getString()).withStyle(ChatFormatting.WHITE)
                            .append(Component.literal("  ").withStyle(ChatFormatting.DARK_GREEN))
                            .append(Component.literal(data.economy().format(money)).withStyle(ChatFormatting.GREEN))
                            .append(Component.literal("  " + shards + " shards").withStyle(ChatFormatting.LIGHT_PURPLE))
                            .append(Component.literal("  " + formatPlaytime(seconds)).withStyle(ChatFormatting.YELLOW)),
                    true);
        }
    }

    private static String formatPlaytime(int seconds) {
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        if (hours > 0) return hours + "h " + minutes + "m";
        return minutes + "m";
    }
}
