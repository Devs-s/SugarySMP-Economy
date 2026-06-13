package net.sugarysmp;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class CasinoMenu extends AbstractContainerMenu {
    private static final int MENU_SIZE = 54;
    private static final int SLOT_BET = 4;
    private static final int SLOT_MINUS_BIG = 0;
    private static final int SLOT_MINUS_SMALL = 1;
    private static final int SLOT_PLUS_SMALL = 7;
    private static final int SLOT_PLUS_BIG = 8;
    private static final int SLOT_STATS = 49;
    private static final Map<UUID, Double> BETS = new HashMap<>();

    private final SimpleContainer display = new SimpleContainer(MENU_SIZE);
    private final ServerPlayer player;

    private CasinoMenu(int containerId, Inventory inventory, ServerPlayer player) {
        super(MenuType.GENERIC_9x6, containerId);
        this.player = player;
        for (int i = 0; i < MENU_SIZE; i++) {
            addSlot(new DisplaySlot(display, i, 8 + (i % 9) * 18, 18 + (i / 9) * 18));
        }
        addPlayerInventory(inventory);
        redraw();
    }

    public static void open(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, viewer) -> new CasinoMenu(containerId, inventory, player),
                Component.literal("Sugary Casino")));
    }

    private void redraw() {
        for (int i = 0; i < MENU_SIZE; i++) display.setItem(i, ItemStack.EMPTY);
        double bet = bet(player);
        SugaryData data = SugaryServices.data(player.level().getServer());

        display.setItem(SLOT_MINUS_BIG, named(Items.RED_CONCRETE, "-$10K", ChatFormatting.RED,
                "Lower bet by $10,000"));
        display.setItem(SLOT_MINUS_SMALL, named(Items.RED_WOOL, "-$1K", ChatFormatting.RED,
                "Lower bet by $1,000"));
        display.setItem(SLOT_BET, named(Items.EMERALD, "Current Bet", ChatFormatting.GREEN,
                data.economy().format(bet), "Click games below to play"));
        display.setItem(SLOT_PLUS_SMALL, named(Items.LIME_WOOL, "+$1K", ChatFormatting.GREEN,
                "Raise bet by $1,000"));
        display.setItem(SLOT_PLUS_BIG, named(Items.LIME_CONCRETE, "+$10K", ChatFormatting.GREEN,
                "Raise bet by $10,000"));

        display.setItem(19, named(Items.GOLD_INGOT, "Coinflip", ChatFormatting.GOLD,
                "50/50 chance", "Pays 2x"));
        display.setItem(20, named(Items.DIAMOND, "Slots", ChatFormatting.AQUA,
                "Pair pays 2x", "Triple pays 8x", "Netherite jackpot pays 15x"));
        display.setItem(21, named(Items.PAPER, "Dice: 1", ChatFormatting.YELLOW,
                "Guess exact roll", "Pays 5x"));
        display.setItem(22, named(Items.PAPER, "Dice: 2", ChatFormatting.YELLOW,
                "Guess exact roll", "Pays 5x"));
        display.setItem(23, named(Items.PAPER, "Dice: 3", ChatFormatting.YELLOW,
                "Guess exact roll", "Pays 5x"));
        display.setItem(24, named(Items.PAPER, "Dice: 4", ChatFormatting.YELLOW,
                "Guess exact roll", "Pays 5x"));
        display.setItem(25, named(Items.PAPER, "Dice: 5", ChatFormatting.YELLOW,
                "Guess exact roll", "Pays 5x"));
        display.setItem(26, named(Items.PAPER, "Dice: 6", ChatFormatting.YELLOW,
                "Guess exact roll", "Pays 5x"));

        display.setItem(29, named(Items.REDSTONE, "Roulette: Red", ChatFormatting.RED,
                "Pays 2x"));
        display.setItem(30, named(Items.BLACK_CONCRETE, "Roulette: Black", ChatFormatting.DARK_GRAY,
                "Pays 2x"));
        display.setItem(31, named(Items.EMERALD_BLOCK, "Roulette: Green", ChatFormatting.GREEN,
                "Rare hit", "Pays 14x"));
        display.setItem(33, named(Items.ARROW, "High-Low: Low", ChatFormatting.WHITE,
                "Win on 1-49", "Pays 2x"));
        display.setItem(34, named(Items.SPECTRAL_ARROW, "High-Low: High", ChatFormatting.WHITE,
                "Win on 52-100", "Pays 2x"));

        CasinoStore.Stats stats = data.casino().stats(player.getUUID());
        display.setItem(SLOT_STATS, named(Items.BOOK, "Casino Stats", ChatFormatting.LIGHT_PURPLE,
                stats.games() + " games",
                stats.wins() + " wins / " + stats.losses() + " losses",
                "Profit: " + data.economy().format(stats.profit())));
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player clicker) {
        if (!(clicker instanceof ServerPlayer serverPlayer)) return;
        if (slotId >= 0 && slotId < MENU_SIZE) {
            handleClick(serverPlayer, slotId);
            return;
        }
        super.clicked(slotId, button, clickType, clicker);
    }

    private void handleClick(ServerPlayer clicker, int slotId) {
        switch (slotId) {
            case SLOT_MINUS_BIG -> adjustBet(clicker, -10_000.0);
            case SLOT_MINUS_SMALL -> adjustBet(clicker, -1_000.0);
            case SLOT_PLUS_SMALL -> adjustBet(clicker, 1_000.0);
            case SLOT_PLUS_BIG -> adjustBet(clicker, 10_000.0);
            case 19 -> coinflip(clicker);
            case 20 -> slots(clicker);
            case 21, 22, 23, 24, 25, 26 -> dice(clicker, slotId - 20);
            case 29 -> roulette(clicker, "red");
            case 30 -> roulette(clicker, "black");
            case 31 -> roulette(clicker, "green");
            case 33 -> highLow(clicker, "low");
            case 34 -> highLow(clicker, "high");
            default -> {
            }
        }
        redraw();
    }

    private static void adjustBet(ServerPlayer player, double delta) {
        double next = Math.max(100.0, Math.min(1_000_000.0, bet(player) + delta));
        BETS.put(player.getUUID(), next);
    }

    private static double bet(ServerPlayer player) {
        return BETS.getOrDefault(player.getUUID(), 1_000.0);
    }

    private static void coinflip(ServerPlayer player) {
        boolean win = ThreadLocalRandom.current().nextBoolean();
        resolve(player, bet(player), win ? bet(player) * 2.0 : 0.0,
                "Coinflip landed " + (win ? "heads" : "tails") + ".");
    }

    private static void slots(ServerPlayer player) {
        String[] symbols = {"diamond", "emerald", "gold", "redstone", "coal", "netherite"};
        int a = ThreadLocalRandom.current().nextInt(symbols.length);
        int b = ThreadLocalRandom.current().nextInt(symbols.length);
        int c = ThreadLocalRandom.current().nextInt(symbols.length);
        double multiplier = 0.0;
        String result = "no match";
        if (a == b && b == c) {
            multiplier = a == symbols.length - 1 ? 15.0 : 8.0;
            result = "triple " + symbols[a];
        } else if (a == b || a == c || b == c) {
            multiplier = 2.0;
            result = "pair";
        }
        resolve(player, bet(player), bet(player) * multiplier,
                "Slots rolled [" + symbols[a] + " | " + symbols[b] + " | " + symbols[c] + "] " + result + ".");
    }

    private static void dice(ServerPlayer player, int guess) {
        int roll = ThreadLocalRandom.current().nextInt(1, 7);
        resolve(player, bet(player), roll == guess ? bet(player) * 5.0 : 0.0,
                "Dice rolled " + roll + ". You guessed " + guess + ".");
    }

    private static void roulette(ServerPlayer player, String guess) {
        int roll = ThreadLocalRandom.current().nextInt(37);
        String landed = roll == 0 ? "green" : roll % 2 == 0 ? "black" : "red";
        double multiplier = guess.equals(landed) ? (landed.equals("green") ? 14.0 : 2.0) : 0.0;
        resolve(player, bet(player), bet(player) * multiplier,
                "Roulette landed " + landed + " " + roll + ". You picked " + guess + ".");
    }

    private static void highLow(ServerPlayer player, String guess) {
        int roll = ThreadLocalRandom.current().nextInt(1, 101);
        boolean win = ("low".equals(guess) && roll <= 49) || ("high".equals(guess) && roll >= 52);
        resolve(player, bet(player), win ? bet(player) * 2.0 : 0.0,
                "High-low rolled " + roll + ". You picked " + guess + ".");
    }

    private static void resolve(ServerPlayer player, double wager, double payout, String detail) {
        SugaryData data = SugaryServices.data(player.level().getServer());
        if (!data.economy().withdraw(player.getUUID(), wager)) {
            player.sendSystemMessage(Component.literal("[Sugary] You do not have enough money for that bet.")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (payout > 0.0) data.economy().deposit(player.getUUID(), payout);
        data.casino().record(player.getUUID(), wager, payout);
        BalanceHudSync.sync(player);
        if (payout > wager) {
            player.sendSystemMessage(Component.literal("[Sugary] " + detail + " You won "
                    + data.economy().format(payout) + " total, profit "
                    + data.economy().format(payout - wager) + ".").withStyle(ChatFormatting.GREEN));
            if (payout >= wager * 10.0) {
                player.level().getServer().getPlayerList().broadcastSystemMessage(Component.literal("[Sugary] "
                        + player.getName().getString() + " hit a casino jackpot for "
                        + data.economy().format(payout) + "!").withStyle(ChatFormatting.GOLD), false);
            }
        } else {
            player.sendSystemMessage(Component.literal("[Sugary] " + detail + " You lost "
                    + data.economy().format(wager) + ".").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotId) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        }
    }

    private static ItemStack named(Item item, String name, ChatFormatting color, String... lore) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(color));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) {
            lines.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
        }
        stack.set(DataComponents.LORE, new ItemLore(lines));
        return stack;
    }

    private static final class DisplaySlot extends Slot {
        private DisplaySlot(SimpleContainer container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }
}
