package net.sugarysmp;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class AuctionExpiryManager {
    private AuctionExpiryManager() {
    }

    public static void tick(MinecraftServer server) {
        SugaryData data = SugaryServices.data(server);
        for (AuctionStore.Listing listing : data.auctions().removeExpired()) {
            if (AuctionStore.isServerListing(listing)) continue;
            data.auctionReturns().add(listing.seller(), listing.itemId(), listing.count());
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            deliver(player, data);
        }
    }

    public static void deliver(ServerPlayer player) {
        deliver(player, SugaryServices.data(player.level().getServer()));
    }

    private static void deliver(ServerPlayer player, SugaryData data) {
        int delivered = data.auctionReturns().deliver(player);
        if (delivered > 0) {
            player.sendSystemMessage(Component.literal("[Sugary] Returned " + delivered
                    + " expired auction item(s).").withStyle(ChatFormatting.YELLOW));
        }
    }
}
