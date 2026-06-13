package net.sugarysmp;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.sugarysmp.pricing.SellPriceCalculator;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AutoSellManager {
    private static final Map<UUID, PendingSale> PENDING = new HashMap<>();
    private static final int SUMMARY_INTERVAL_TICKS = 20 * 10;

    private AutoSellManager() {
    }

    public static void tick(MinecraftServer server) {
        SugaryData data = SugaryServices.data(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sellMatching(player, data);
        }
    }

    private static void sellMatching(ServerPlayer player, SugaryData data) {
        AutoSellStore autoSell = data.autoSell();
        if (!autoSell.enabled(player.getUUID())) return;

        int sold = 0;
        double total = 0.0;
        double multiplier = data.sellBoosters().multiplier(player.getUUID());
        Map<Item, SoldItem> soldItems = new HashMap<>();
        SellPriceCalculator calculator = new SellPriceCalculator(data.prices());
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (stack.isEmpty() || stack.is(Items.AIR)) continue;
            if (!autoSell.contains(player.getUUID(), stack.getItem())) continue;

            int count = stack.getCount();
            Item item = stack.getItem();
            SellPriceCalculator.SalePrice salePrice = calculator.calculate(item, count);
            double boostedTotal = salePrice.total() * multiplier;
            sold += count;
            total += boostedTotal;
            SoldItem soldItem = soldItems.computeIfAbsent(item, ignored -> new SoldItem());
            soldItem.count += count;
            soldItem.total += boostedTotal;
            stack.shrink(count);
        }

        if (sold <= 0 || total <= 0.0) return;
        data.economy().deposit(player.getUUID(), total);
        soldItems.forEach((item, soldItem) -> data.auctions().addServerListing(item, soldItem.count, soldItem.total));
        BalanceHudSync.sync(player);
        PendingSale pending = PENDING.computeIfAbsent(player.getUUID(), uuid -> new PendingSale());
        pending.sold += sold;
        pending.total += total;
        if (player.level().getServer().getTickCount() - pending.lastSummaryTick >= SUMMARY_INTERVAL_TICKS) {
            String boostText = multiplier > 1.0 ? " with " + multiplier + "x booster" : "";
            player.sendSystemMessage(Component.literal("[Sugary] Auto-sold " + pending.sold + " items for "
                    + data.economy().format(pending.total) + boostText + ".").withStyle(ChatFormatting.GREEN));
            pending.sold = 0;
            pending.total = 0.0;
            pending.lastSummaryTick = player.level().getServer().getTickCount();
        }
    }

    private static final class PendingSale {
        private int sold;
        private double total;
        private int lastSummaryTick;
    }

    private static final class SoldItem {
        private int count;
        private double total;
    }
}
