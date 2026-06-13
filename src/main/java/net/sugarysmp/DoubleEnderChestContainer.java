package net.sugarysmp;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class DoubleEnderChestContainer extends SimpleContainer {
    private final ServerPlayer player;
    private boolean dirty;

    public DoubleEnderChestContainer(ServerPlayer player) {
        super(DoubleEnderChestStore.TOTAL_SIZE);
        this.player = player;

        PlayerEnderChestContainer vanilla = player.getEnderChestInventory();
        for (int i = 0; i < DoubleEnderChestStore.VANILLA_SIZE; i++) {
            super.setItem(i, vanilla.getItem(i).copy());
        }

        List<ItemStack> extra = SugaryServices.data(player.level().getServer()).doubleEnderChest()
                .load(player.getUUID());
        for (int i = 0; i < DoubleEnderChestStore.EXTRA_SIZE; i++) {
            super.setItem(DoubleEnderChestStore.VANILLA_SIZE + i, extra.get(i).copy());
        }
        this.dirty = false;
    }

    @Override
    public void setChanged() {
        dirty = true;
        super.setChanged();
    }

    public void save() {
        if (!dirty) return;

        PlayerEnderChestContainer vanilla = player.getEnderChestInventory();
        for (int i = 0; i < DoubleEnderChestStore.VANILLA_SIZE; i++) {
            vanilla.setItem(i, getItem(i).copy());
        }
        vanilla.setChanged();

        List<ItemStack> extra = new ArrayList<>(DoubleEnderChestStore.EXTRA_SIZE);
        for (int i = 0; i < DoubleEnderChestStore.EXTRA_SIZE; i++) {
            extra.add(getItem(DoubleEnderChestStore.VANILLA_SIZE + i).copy());
        }
        SugaryServices.data(player.level().getServer()).doubleEnderChest().save(player.getUUID(), extra);
        dirty = false;
    }
}
