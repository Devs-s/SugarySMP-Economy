package net.sugarysmp;

import net.minecraft.ChatFormatting;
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
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class AuctionMenu extends AbstractContainerMenu {
    private static final int MENU_SIZE = 54;
    private static final int ITEMS_PER_PAGE = 45;
    private static final int TOTEM_PRICE = 25_000;
    private static final ServerShopEntry[] SERVER_SHOP = {
            new ServerShopEntry("totem", Items.TOTEM_OF_UNDYING, 1, TOTEM_PRICE, "Totem Shop", "totem_of_undying"),
            new ServerShopEntry("cow_spawn_egg", Items.COW_SPAWN_EGG, 1, 75_000, "Cow Spawn Egg", "cow food farm beef leather"),
            new ServerShopEntry("chicken_spawn_egg", Items.CHICKEN_SPAWN_EGG, 1, 45_000, "Chicken Spawn Egg", "chicken food farm feathers eggs"),
            new ServerShopEntry("pig_spawn_egg", Items.PIG_SPAWN_EGG, 1, 50_000, "Pig Spawn Egg", "pig food farm pork"),
            new ServerShopEntry("sheep_spawn_egg", Items.SHEEP_SPAWN_EGG, 1, 55_000, "Sheep Spawn Egg", "sheep food farm wool mutton"),
            new ServerShopEntry("rabbit_spawn_egg", Items.RABBIT_SPAWN_EGG, 1, 40_000, "Rabbit Spawn Egg", "rabbit food farm hide"),
            new ServerShopEntry("mooshroom_spawn_egg", Items.MOOSHROOM_SPAWN_EGG, 1, 150_000, "Mooshroom Spawn Egg", "mooshroom mushroom cow stew food"),
            new ServerShopEntry("cod_spawn_egg", Items.COD_SPAWN_EGG, 1, 30_000, "Cod Spawn Egg", "cod fish food"),
            new ServerShopEntry("salmon_spawn_egg", Items.SALMON_SPAWN_EGG, 1, 35_000, "Salmon Spawn Egg", "salmon fish food"),
            new ServerShopEntry("tropical_fish_spawn_egg", Items.TROPICAL_FISH_SPAWN_EGG, 1, 35_000, "Tropical Fish Spawn Egg", "tropical fish"),
            new ServerShopEntry("goat_spawn_egg", Items.GOAT_SPAWN_EGG, 1, 65_000, "Goat Spawn Egg", "goat milk farm"),
            new ServerShopEntry("bee_spawn_egg", Items.BEE_SPAWN_EGG, 1, 60_000, "Bee Spawn Egg", "bee honey farm"),
            new ServerShopEntry("turtle_spawn_egg", Items.TURTLE_SPAWN_EGG, 1, 75_000, "Turtle Spawn Egg", "turtle scute farm"),
            new ServerShopEntry("armadillo_spawn_egg", Items.ARMADILLO_SPAWN_EGG, 1, 75_000, "Armadillo Spawn Egg", "armadillo scute farm"),
            new ServerShopEntry("frog_spawn_egg", Items.FROG_SPAWN_EGG, 1, 75_000, "Frog Spawn Egg", "frog froglight farm"),
            new ServerShopEntry("sniffer_spawn_egg", Items.SNIFFER_SPAWN_EGG, 1, 125_000, "Sniffer Spawn Egg", "sniffer seeds"),
            new ServerShopEntry("horse_spawn_egg", Items.HORSE_SPAWN_EGG, 1, 90_000, "Horse Spawn Egg", "horse travel"),
            new ServerShopEntry("donkey_spawn_egg", Items.DONKEY_SPAWN_EGG, 1, 85_000, "Donkey Spawn Egg", "donkey storage"),
            new ServerShopEntry("mule_spawn_egg", Items.MULE_SPAWN_EGG, 1, 85_000, "Mule Spawn Egg", "mule storage"),
            new ServerShopEntry("llama_spawn_egg", Items.LLAMA_SPAWN_EGG, 1, 80_000, "Llama Spawn Egg", "llama caravan"),
            new ServerShopEntry("camel_spawn_egg", Items.CAMEL_SPAWN_EGG, 1, 100_000, "Camel Spawn Egg", "camel travel"),
            new ServerShopEntry("cat_spawn_egg", Items.CAT_SPAWN_EGG, 1, 55_000, "Cat Spawn Egg", "cat pet creeper"),
            new ServerShopEntry("wolf_spawn_egg", Items.WOLF_SPAWN_EGG, 1, 60_000, "Wolf Spawn Egg", "wolf dog pet"),
            new ServerShopEntry("parrot_spawn_egg", Items.PARROT_SPAWN_EGG, 1, 60_000, "Parrot Spawn Egg", "parrot pet"),
            new ServerShopEntry("fox_spawn_egg", Items.FOX_SPAWN_EGG, 1, 65_000, "Fox Spawn Egg", "fox"),
            new ServerShopEntry("panda_spawn_egg", Items.PANDA_SPAWN_EGG, 1, 95_000, "Panda Spawn Egg", "panda"),
            new ServerShopEntry("axolotl_spawn_egg", Items.AXOLOTL_SPAWN_EGG, 1, 75_000, "Axolotl Spawn Egg", "axolotl aquatic"),
            new ServerShopEntry("squid_spawn_egg", Items.SQUID_SPAWN_EGG, 1, 40_000, "Squid Spawn Egg", "squid ink"),
            new ServerShopEntry("glow_squid_spawn_egg", Items.GLOW_SQUID_SPAWN_EGG, 1, 55_000, "Glow Squid Spawn Egg", "glow squid ink"),
            new ServerShopEntry("allay_spawn_egg", Items.ALLAY_SPAWN_EGG, 1, 150_000, "Allay Spawn Egg", "allay helper")
    };

    private static final int SLOT_TOTEM_SHOP = 45;
    private static final int SLOT_FILTER = 46;
    private static final int SLOT_RELOAD = 47;
    private static final int SLOT_SEARCH = 48;
    private static final int SLOT_YOUR_ITEMS = 49;
    private static final int SLOT_PREVIOUS = 52;
    private static final int SLOT_NEXT = 53;
    private static final int SLOT_CONFIRM = 30;
    private static final int SLOT_CANCEL = 32;
    private static final int SLOT_MINUS_TEN = 19;
    private static final int SLOT_MINUS_ONE = 20;
    private static final int SLOT_PLUS_ONE = 24;
    private static final int SLOT_PLUS_TEN = 25;
    private static final int SLOT_PLUS_STACK = 31;

    private final SimpleContainer display = new SimpleContainer(MENU_SIZE);
    private final ServerPlayer player;
    private final String query;
    private final int page;
    private final SortMode sortMode;
    private final ViewMode viewMode;
    private final DisplayEntry confirmEntry;
    private final List<DisplayEntry> pageEntries;

    private AuctionMenu(int containerId, Inventory inventory, ServerPlayer player, ViewMode viewMode, String query,
                        int page, SortMode sortMode, DisplayEntry confirmEntry) {
        super(MenuType.GENERIC_9x6, containerId);
        this.player = player;
        this.viewMode = viewMode;
        this.query = query == null ? "" : query;
        this.page = Math.max(0, page);
        this.sortMode = sortMode;
        this.confirmEntry = confirmEntry;
        this.pageEntries = confirmEntry == null ? entriesFor(player, viewMode, this.query, sortMode) : List.of();

        for (int i = 0; i < MENU_SIZE; i++) {
            addSlot(new DisplaySlot(display, i, 8 + (i % 9) * 18, 18 + (i / 9) * 18));
        }
        addPlayerInventory(inventory);
        redraw();
    }

    public static void open(ServerPlayer player) {
        open(player, ViewMode.ALL, "", 0, SortMode.RECENT);
    }

    public static void openSearch(ServerPlayer player, String query) {
        open(player, ViewMode.ALL, query, 0, SortMode.RECENT);
    }

    public static void openOwn(ServerPlayer player) {
        open(player, ViewMode.OWN, "", 0, SortMode.RECENT);
    }

    public static void open(ServerPlayer player, ViewMode viewMode, String query, int page, SortMode sortMode) {
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, viewer) -> new AuctionMenu(containerId, inventory, player, viewMode, query, page, sortMode, null),
                Component.literal(viewMode == ViewMode.OWN ? "Your Auction Items" : "Auction")));
    }

    public static void openConfirmListing(ServerPlayer player, String listingId) {
        openConfirmListing(player, listingId, 1);
    }

    public static void openConfirmListing(ServerPlayer player, String listingId, int quantity) {
        AuctionStore.Listing listing = SugaryServices.data(player.level().getServer()).auctions().get(listingId);
        if (listing == null) {
            ServerShopEntry shopEntry = serverShopEntry(listingId);
            if (shopEntry != null) {
                openConfirm(player, shopEntry.displayEntry(Math.max(1, quantity)));
            } else {
                player.sendSystemMessage(Component.literal("[Sugary] Auction listing not found.").withStyle(ChatFormatting.RED));
            }
            return;
        }
        Item item = InventoryUtil.parseItem(listing.itemId());
        if (item == null) {
            player.sendSystemMessage(Component.literal("[Sugary] Auction item is invalid.").withStyle(ChatFormatting.RED));
            return;
        }
        openConfirm(player, DisplayEntry.auction(listing, item));
    }

    public static void openTotemConfirm(ServerPlayer player) {
        openTotemConfirm(player, 1);
    }

    public static void openTotemConfirm(ServerPlayer player, int quantity) {
        ServerShopEntry totem = serverShopEntry("totem");
        openConfirm(player, totem == null ? DisplayEntry.serverShop("totem", Items.TOTEM_OF_UNDYING, 1, TOTEM_PRICE, "Server Shop")
                : totem.displayEntry(Math.max(1, quantity)));
    }

    private static void openConfirm(ServerPlayer player, DisplayEntry entry) {
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, viewer) -> new AuctionMenu(containerId, inventory, player, ViewMode.CONFIRM, "", 0, SortMode.RECENT, entry),
                Component.literal("Confirm Purchase")));
    }

    private void redraw() {
        for (int i = 0; i < MENU_SIZE; i++) {
            display.setItem(i, ItemStack.EMPTY);
        }
        if (confirmEntry != null) {
            drawConfirm();
        } else {
            drawListings();
        }
    }

    private void drawListings() {
        int start = page * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, pageEntries.size());
        for (int i = start; i < end; i++) {
            display.setItem(i - start, pageEntries.get(i).displayItem());
        }

        display.setItem(SLOT_TOTEM_SHOP, named(Items.TOTEM_OF_UNDYING, "Totem Shop", ChatFormatting.LIGHT_PURPLE,
                "Buy Totem of Undying", "$25,000 each"));
        display.setItem(SLOT_FILTER, named(Items.HOPPER, "Filter", ChatFormatting.AQUA,
                "Click to change", sortMode.nextLine()));
        display.setItem(SLOT_RELOAD, named(Items.ANVIL, "Reload Auction", ChatFormatting.GREEN,
                "Click to refresh listings"));
        display.setItem(SLOT_SEARCH, named(Items.OAK_SIGN, "Search", ChatFormatting.YELLOW,
                "Use /ah search <letters>", query.isBlank() ? "Showing all items" : "Search: " + query));
        display.setItem(SLOT_YOUR_ITEMS, named(Items.CHEST, "Your Items", ChatFormatting.GOLD,
                "Click to view your listings"));
        if (page > 0) {
            display.setItem(SLOT_PREVIOUS, named(Items.ARROW, "Previous Page", ChatFormatting.WHITE,
                    "Click to go back"));
        }
        if (end < pageEntries.size()) {
            display.setItem(SLOT_NEXT, named(Items.SPECTRAL_ARROW, "Next Page", ChatFormatting.WHITE,
                    "Click to view next page"));
        }
    }

    private void drawConfirm() {
        display.setItem(22, confirmEntry.displayItem());
        if (confirmEntry.serverShop()) {
            display.setItem(SLOT_MINUS_TEN, named(Items.RED_CONCRETE, "-10", ChatFormatting.RED,
                    "Lower amount by 10", "Amount: " + confirmEntry.count()));
            display.setItem(SLOT_MINUS_ONE, named(Items.RED_WOOL, "-1", ChatFormatting.RED,
                    "Lower amount by 1", "Amount: " + confirmEntry.count()));
            display.setItem(SLOT_PLUS_ONE, named(Items.LIME_WOOL, "+1", ChatFormatting.GREEN,
                    "Raise amount by 1", "Amount: " + confirmEntry.count()));
            display.setItem(SLOT_PLUS_TEN, named(Items.LIME_CONCRETE, "+10", ChatFormatting.GREEN,
                    "Raise amount by 10", "Amount: " + confirmEntry.count()));
            display.setItem(SLOT_PLUS_STACK, named(Items.CHEST, "+Stack", ChatFormatting.GOLD,
                    "Raise amount by " + maxStackSize(confirmEntry.item()), "Amount: " + confirmEntry.count()));
        }
        display.setItem(SLOT_CONFIRM, named(Items.LIME_WOOL, "Confirm Purchase", ChatFormatting.GREEN,
                "Click to buy", "Amount: " + confirmEntry.count(), "Price: " + money(confirmEntry.price())));
        display.setItem(SLOT_CANCEL, named(Items.RED_WOOL, "Cancel", ChatFormatting.RED,
                "Click to go back"));
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player clicker) {
        if (!(clicker instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (slotId >= 0 && slotId < MENU_SIZE) {
            handleMenuClick(serverPlayer, slotId);
            return;
        }
        super.clicked(slotId, button, clickType, clicker);
    }

    private void handleMenuClick(ServerPlayer clicker, int slotId) {
        if (confirmEntry != null) {
            if (slotId == SLOT_CONFIRM) {
                buy(clicker, confirmEntry);
            } else if (slotId == SLOT_CANCEL) {
                open(clicker);
            } else if (confirmEntry.serverShop()) {
                switch (slotId) {
                    case SLOT_MINUS_TEN -> openConfirm(clicker, adjustServerShopQuantity(confirmEntry, -10));
                    case SLOT_MINUS_ONE -> openConfirm(clicker, adjustServerShopQuantity(confirmEntry, -1));
                    case SLOT_PLUS_ONE -> openConfirm(clicker, adjustServerShopQuantity(confirmEntry, 1));
                    case SLOT_PLUS_TEN -> openConfirm(clicker, adjustServerShopQuantity(confirmEntry, 10));
                    case SLOT_PLUS_STACK -> openConfirm(clicker, adjustServerShopQuantity(confirmEntry, maxStackSize(confirmEntry.item())));
                    default -> {
                    }
                }
            }
            return;
        }

        if (slotId < ITEMS_PER_PAGE) {
            int index = page * ITEMS_PER_PAGE + slotId;
            if (index < pageEntries.size()) {
                openConfirm(clicker, pageEntries.get(index));
            }
            return;
        }

        switch (slotId) {
            case SLOT_TOTEM_SHOP -> openTotemConfirm(clicker);
            case SLOT_FILTER -> open(clicker, viewMode, query, 0, sortMode.next());
            case SLOT_RELOAD -> open(clicker, viewMode, query, page, sortMode);
            case SLOT_SEARCH -> clicker.sendSystemMessage(Component.literal("[Sugary] Type /ah search <letters> to search auctions.")
                    .withStyle(ChatFormatting.YELLOW));
            case SLOT_YOUR_ITEMS -> openOwn(clicker);
            case SLOT_PREVIOUS -> {
                if (page > 0) open(clicker, viewMode, query, page - 1, sortMode);
            }
            case SLOT_NEXT -> {
                if ((page + 1) * ITEMS_PER_PAGE < pageEntries.size()) open(clicker, viewMode, query, page + 1, sortMode);
            }
            default -> {
            }
        }
    }

    private static void buy(ServerPlayer buyer, DisplayEntry entry) {
        SugaryData data = SugaryServices.data(buyer.level().getServer());
        if (entry.serverShop()) {
            if (!data.economy().withdraw(buyer.getUUID(), entry.price())) {
                buyer.sendSystemMessage(Component.literal("[Sugary] You need " + data.economy().format(entry.price()) + ".")
                        .withStyle(ChatFormatting.RED));
                return;
            }
            InventoryUtil.giveOrDrop(buyer, entry.item(), entry.count());
            BalanceHudSync.sync(buyer);
            buyer.closeContainer();
            buyer.sendSystemMessage(Component.literal("[Sugary] Bought " + entry.count() + "x "
                    + InventoryUtil.itemId(entry.item()) + " for " + data.economy().format(entry.price()) + ".")
                    .withStyle(ChatFormatting.GREEN));
            return;
        }

        AuctionStore.Listing listing = data.auctions().get(entry.id());
        if (listing == null) {
            buyer.sendSystemMessage(Component.literal("[Sugary] That listing is no longer available.")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (!AuctionStore.isServerListing(listing) && listing.seller().equals(buyer.getUUID())) {
            buyer.sendSystemMessage(Component.literal("[Sugary] You cannot buy your own listing.")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        Item item = InventoryUtil.parseItem(listing.itemId());
        if (item == null || !data.economy().withdraw(buyer.getUUID(), listing.price())) {
            buyer.sendSystemMessage(Component.literal("[Sugary] You cannot buy that listing.")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (!AuctionStore.isServerListing(listing)) {
            data.economy().deposit(listing.seller(), listing.price());
        }
        data.auctions().remove(listing.id());
        InventoryUtil.giveOrDrop(buyer, item, listing.count());
        BalanceHudSync.sync(buyer);
        ServerPlayer seller = AuctionStore.isServerListing(listing) ? null
                : buyer.level().getServer().getPlayerList().getPlayer(listing.seller());
        if (seller != null) {
            BalanceHudSync.sync(seller);
            seller.sendSystemMessage(Component.literal("[Sugary] Your auction " + listing.id() + " sold for "
                    + data.economy().format(listing.price()) + ".").withStyle(ChatFormatting.GREEN));
        }
        buyer.closeContainer();
        buyer.sendSystemMessage(Component.literal("[Sugary] Bought " + listing.count() + "x " + listing.itemId()
                + " for " + data.economy().format(listing.price()) + ".").withStyle(ChatFormatting.GREEN));
    }

    private static DisplayEntry adjustServerShopQuantity(DisplayEntry entry, int delta) {
        int count = Math.max(1, Math.min(999, entry.count() + delta));
        double unitPrice = entry.price() / Math.max(1, entry.count());
        return entry.withCountAndPrice(count, unitPrice * count);
    }

    private static int maxStackSize(Item item) {
        return Math.max(1, item.getDefaultMaxStackSize());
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

    private static List<DisplayEntry> entriesFor(ServerPlayer player, ViewMode viewMode, String query, SortMode sortMode) {
        String needle = query.toLowerCase(Locale.ROOT);
        List<DisplayEntry> entries = new ArrayList<>();
        for (AuctionStore.Listing listing : SugaryServices.data(player.level().getServer()).auctions().active()) {
            if (viewMode == ViewMode.OWN && !listing.seller().equals(player.getUUID())) continue;
            if (!needle.isBlank() && !listing.itemId().toLowerCase(Locale.ROOT).contains(needle)) continue;
            Item item = InventoryUtil.parseItem(listing.itemId());
            if (item != null) entries.add(DisplayEntry.auction(listing, item));
        }
        if (viewMode == ViewMode.ALL) {
            for (ServerShopEntry entry : SERVER_SHOP) {
                if (entry.matches(needle)) {
                    entries.add(entry.displayEntry());
                }
            }
        }
        entries.sort(sortMode.comparator());
        return entries;
    }

    private static ServerShopEntry serverShopEntry(String id) {
        String needle = id == null ? "" : id.toLowerCase(Locale.ROOT);
        for (ServerShopEntry entry : SERVER_SHOP) {
            if (entry.id().equals(needle) || InventoryUtil.itemId(entry.item()).equals(needle)
                    || InventoryUtil.itemId(entry.item()).equals("minecraft:" + needle)) {
                return entry;
            }
        }
        return null;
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

    private static String money(double amount) {
        return EconomyStore.formatCompact(amount);
    }

    public enum ViewMode {
        ALL,
        OWN,
        CONFIRM
    }

    public enum SortMode {
        LOWEST,
        HIGHEST,
        RECENT;

        public SortMode next() {
            return switch (this) {
                case LOWEST -> HIGHEST;
                case HIGHEST -> RECENT;
                case RECENT -> LOWEST;
            };
        }

        public String nextLine() {
            return switch (this) {
                case LOWEST -> "Lowest Price";
                case HIGHEST -> "Highest Price";
                case RECENT -> "Recently Listed";
            };
        }

        public Comparator<DisplayEntry> comparator() {
            return switch (this) {
                case LOWEST -> Comparator.comparingDouble(DisplayEntry::price);
                case HIGHEST -> Comparator.comparingDouble(DisplayEntry::price).reversed();
                case RECENT -> Comparator.comparingLong(DisplayEntry::listedAt).reversed();
            };
        }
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

    private record DisplayEntry(String id, Item item, int count, double price, String sellerName, long listedAt,
                                boolean serverShop) {
        private static DisplayEntry auction(AuctionStore.Listing listing, Item item) {
            return new DisplayEntry(listing.id(), item, listing.count(), listing.price(), listing.sellerName(),
                    listing.listedAt(), false);
        }

        private static DisplayEntry serverShop(String id, Item item, int count, double price, String sellerName) {
            return new DisplayEntry(id, item, count, price, sellerName, System.currentTimeMillis(), true);
        }

        private DisplayEntry withCountAndPrice(int count, double price) {
            return new DisplayEntry(id, item, count, price, sellerName, listedAt, serverShop);
        }

        private ItemStack displayItem() {
            ItemStack stack = new ItemStack(item, Math.max(1, Math.min(64, count)));
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(InventoryUtil.itemId(item)).withStyle(ChatFormatting.WHITE));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.literal("Seller: " + sellerName).withStyle(serverShop ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY));
            lore.add(Component.literal("Amount: " + count).withStyle(ChatFormatting.GRAY));
            lore.add(Component.literal("Price: " + money(price)).withStyle(ChatFormatting.GREEN));
            if (serverShop && count > 1) {
                lore.add(Component.literal("Each: " + money(price / count)).withStyle(ChatFormatting.DARK_GREEN));
            }
            lore.add(Component.literal("Click to buy").withStyle(ChatFormatting.YELLOW));
            if (!serverShop) lore.add(Component.literal("ID: " + id).withStyle(ChatFormatting.DARK_GRAY));
            stack.set(DataComponents.LORE, new ItemLore(lore));
            return stack;
        }
    }

    private record ServerShopEntry(String id, Item item, int count, double price, String name, String aliases) {
        private boolean matches(String query) {
            if (query == null || query.isBlank()) return true;
            String haystack = (id + " " + name + " " + aliases + " " + InventoryUtil.itemId(item)).toLowerCase(Locale.ROOT);
            return haystack.contains(query);
        }

        private DisplayEntry displayEntry() {
            return displayEntry(count);
        }

        private DisplayEntry displayEntry(int quantity) {
            int amount = Math.max(1, Math.min(999, quantity));
            double unitPrice = price / Math.max(1, count);
            return DisplayEntry.serverShop(id, item, amount, unitPrice * amount, "Server Shop");
        }
    }
}
