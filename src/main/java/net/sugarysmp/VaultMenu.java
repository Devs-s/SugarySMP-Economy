package net.sugarysmp;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.util.ArrayList;
import java.util.List;

public final class VaultMenu extends AbstractContainerMenu {
    private static final int SHULKER_SIZE = 27;

    private final DoubleEnderChestContainer vault;
    private final int vaultSize;
    private final int vaultRows;

    private VaultMenu(int containerId, Inventory inventory, DoubleEnderChestContainer vault) {
        this(containerId, inventory, vault, rowsFor(vault));
    }

    private VaultMenu(int containerId, Inventory inventory, DoubleEnderChestContainer vault, int rows) {
        super(menuType(rows), containerId);
        this.vault = vault;
        this.vaultSize = Math.min(vault.getContainerSize(), rows * 9);
        this.vaultRows = rows;
        addContainerSlots(vault, vaultSize, Slot::new);
        addPlayerInventory(inventory, playerInventoryY(vaultRows));
    }

    public static void open(ServerPlayer player) {
        DoubleEnderChestContainer vault = new DoubleEnderChestContainer(player);
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, viewer) -> new VaultMenu(containerId, inventory, vault),
                Component.literal("Double Ender Chest")));
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player clicker) {
        if (clicker instanceof ServerPlayer serverPlayer
                && slotId >= 0 && slotId < vaultSize
                && getCarried().isEmpty()) {
            ItemStack stack = vault.getItem(slotId);
            if (isShulkerBox(stack)) {
                ShulkerVaultMenu.open(serverPlayer, vault, slotId, stack);
                return;
            }
        }
        super.clicked(slotId, button, clickType, clicker);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotId) {
        return moveBetweenVaultAndPlayer(slotId, vaultSize);
    }

    @Override
    public boolean stillValid(Player player) {
        return vault.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        vault.save();
        super.removed(player);
    }

    private ItemStack moveBetweenVaultAndPlayer(int slotId, int containerSize) {
        if (slotId < 0 || slotId >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(slotId);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (slotId < containerSize) {
            if (!moveItemStackTo(stack, containerSize, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, containerSize, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    private void addContainerSlots(Container container, int containerSize, SlotFactory slotFactory) {
        int rows = rowsFor(containerSize);
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < 9; col++) {
                int index = col + row * 9;
                if (index >= containerSize) return;
                addSlot(slotFactory.create(container, index, 8 + col * 18, 18 + row * 18));
            }
        }
    }

    private void addPlayerInventory(Inventory inventory, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, y + 58));
        }
    }

    private static int rowsFor(Container container) {
        return rowsFor(container.getContainerSize());
    }

    private static int rowsFor(int containerSize) {
        return Math.max(1, Math.min(6, (containerSize + 8) / 9));
    }

    private static int playerInventoryY(int containerRows) {
        return 84 + Math.max(0, containerRows - 3) * 18;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static MenuType<?> menuType(int rows) {
        return switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            case 6 -> MenuType.GENERIC_9x6;
            default -> MenuType.GENERIC_9x3;
        };
    }

    private static boolean isShulkerBox(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof ShulkerBoxBlock;
    }

    private interface SlotFactory {
        Slot create(Container container, int index, int x, int y);
    }

    private static final class ShulkerVaultMenu extends AbstractContainerMenu {
        private final DoubleEnderChestContainer source;
        private final int sourceSlot;
        private final SimpleContainer shulkerContents = new SimpleContainer(SHULKER_SIZE);

        private ShulkerVaultMenu(int containerId, Inventory inventory, DoubleEnderChestContainer source,
                                 int sourceSlot, ItemStack shulkerStack) {
            super(MenuType.GENERIC_9x3, containerId);
            this.source = source;
            this.sourceSlot = sourceSlot;

            ItemContainerContents contents = shulkerStack.getOrDefault(DataComponents.CONTAINER,
                    ItemContainerContents.EMPTY);
            contents.copyInto(shulkerContents.getItems());

            addShulkerSlots();
            addPlayerInventory(inventory);
        }

        private static void open(ServerPlayer player, DoubleEnderChestContainer source, int sourceSlot,
                                 ItemStack shulkerStack) {
            Component name = Component.literal("Vault: ").withStyle(ChatFormatting.DARK_PURPLE)
                    .append(shulkerStack.getHoverName());
            player.openMenu(new SimpleMenuProvider(
                    (containerId, inventory, viewer) -> new ShulkerVaultMenu(containerId, inventory, source,
                            sourceSlot, shulkerStack),
                    name));
        }

        @Override
        public ItemStack quickMoveStack(Player player, int slotId) {
            return moveBetweenShulkerAndPlayer(slotId);
        }

        @Override
        public boolean stillValid(Player player) {
            ItemStack stack = source.getItem(sourceSlot);
            return source.stillValid(player) && isShulkerBox(stack);
        }

        @Override
        public void removed(Player player) {
            saveContents();
            super.removed(player);
        }

        private ItemStack moveBetweenShulkerAndPlayer(int slotId) {
            if (slotId < 0 || slotId >= slots.size()) return ItemStack.EMPTY;
            Slot slot = slots.get(slotId);
            if (!slot.hasItem()) return ItemStack.EMPTY;

            ItemStack stack = slot.getItem();
            ItemStack original = stack.copy();
            if (slotId < SHULKER_SIZE) {
                if (!moveItemStackTo(stack, SHULKER_SIZE, slots.size(), true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(stack, 0, SHULKER_SIZE, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            return original;
        }

        private void saveContents() {
            ItemStack shulkerStack = source.getItem(sourceSlot);
            if (!isShulkerBox(shulkerStack)) return;

            List<ItemStack> items = new ArrayList<>(SHULKER_SIZE);
            for (int i = 0; i < SHULKER_SIZE; i++) {
                items.add(shulkerContents.getItem(i).copy());
            }
            shulkerStack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
            source.setItem(sourceSlot, shulkerStack);
            source.setChanged();
            source.save();
        }

        private void addShulkerSlots() {
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    int index = col + row * 9;
                    addSlot(new ShulkerContentSlot(shulkerContents, index, 8 + col * 18, 18 + row * 18));
                }
            }
        }

        private void addPlayerInventory(Inventory inventory) {
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
                }
            }
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col, 8 + col * 18, 142));
            }
        }
    }

    private static final class ShulkerContentSlot extends Slot {
        private ShulkerContentSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !isShulkerBox(stack);
        }
    }
}
