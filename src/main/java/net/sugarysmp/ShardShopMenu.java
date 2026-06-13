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
import java.util.List;

public final class ShardShopMenu extends AbstractContainerMenu {
    private static final int MENU_SIZE = 54;
    private static final ShopItem[] ITEMS = {
            new ShopItem(10, Items.SPAWNER, 1, 1500, "Spawner", "Donut-style shard shop item"),
            new ShopItem(12, Items.TRIPWIRE_HOOK, 1, 500, "Common Key", "Crate key token"),
            new ShopItem(13, Items.TRIPWIRE_HOOK, 1, 1000, "Prime Key", "Better crate key token"),
            new ShopItem(14, Items.AMETHYST_SHARD, 1, 2500, "Amethyst Key", "High-tier crate key token"),
            new ShopItem(16, Items.EXPERIENCE_BOTTLE, 16, 250, "XP Bottles", "16x bottle o' enchanting"),
            new ShopItem(28, Items.TOTEM_OF_UNDYING, 1, 750, "Totem", "Shard shop totem"),
            new ShopItem(30, Items.DIAMOND, 16, 350, "Diamonds", "16x diamond"),
            new ShopItem(32, Items.ENDER_PEARL, 16, 125, "Ender Pearls", "16x ender pearl"),
            new ShopItem(34, Items.GOLDEN_APPLE, 4, 300, "Golden Apples", "4x golden apple")
    };

    private final SimpleContainer display = new SimpleContainer(MENU_SIZE);
    private final ServerPlayer player;

    private ShardShopMenu(int containerId, Inventory inventory, ServerPlayer player) {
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
                (containerId, inventory, viewer) -> new ShardShopMenu(containerId, inventory, player),
                Component.literal("Shard Shop")));
    }

    private void redraw() {
        for (int i = 0; i < MENU_SIZE; i++) display.setItem(i, ItemStack.EMPTY);
        int shards = SugaryServices.data(player.level().getServer()).shards().balance(player.getUUID());
        display.setItem(4, named(Items.AMETHYST_SHARD, "Shard Shop", ChatFormatting.LIGHT_PURPLE,
                "Your shards: " + shards, "AFK earns 1 shard/min", "Player kills earn 10 shards"));
        for (ShopItem item : ITEMS) {
            display.setItem(item.slot(), item.display());
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player clicker) {
        if (!(clicker instanceof ServerPlayer serverPlayer)) return;
        if (slotId >= 0 && slotId < MENU_SIZE) {
            for (ShopItem item : ITEMS) {
                if (item.slot() == slotId) {
                    buy(serverPlayer, item);
                    redraw();
                    broadcastChanges();
                    return;
                }
            }
            return;
        }
        super.clicked(slotId, button, clickType, clicker);
    }

    private static void buy(ServerPlayer player, ShopItem item) {
        SugaryData data = SugaryServices.data(player.level().getServer());
        if (!data.shards().withdraw(player.getUUID(), item.shards())) {
            player.sendSystemMessage(Component.literal("[Sugary] You need " + item.shards() + " shards.")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        ItemStack stack = new ItemStack(item.item(), item.count());
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(item.name()).withStyle(ChatFormatting.LIGHT_PURPLE));
        InventoryUtil.giveOrDrop(player, stack);
        BalanceHudSync.sync(player);
        player.sendSystemMessage(Component.literal("[Sugary] Bought " + item.count() + "x " + item.name()
                + " for " + item.shards() + " shards.").withStyle(ChatFormatting.GREEN));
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
        for (String line : lore) lines.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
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

    private record ShopItem(int slot, Item item, int count, int shards, String name, String description) {
        private ItemStack display() {
            return named(item, name, ChatFormatting.AQUA,
                    description,
                    "Cost: " + shards + " shards",
                    "Click to buy");
        }
    }
}
