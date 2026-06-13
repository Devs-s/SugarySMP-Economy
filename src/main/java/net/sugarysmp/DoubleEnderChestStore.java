package net.sugarysmp;

import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class DoubleEnderChestStore {
    public static final int VANILLA_SIZE = 27;
    public static final int EXTRA_SIZE = 27;
    public static final int TOTAL_SIZE = VANILLA_SIZE + EXTRA_SIZE;

    private final MinecraftServer server;
    private final Path folder;

    public DoubleEnderChestStore(MinecraftServer server, Path folder) {
        this.server = server;
        this.folder = folder;
    }

    public List<ItemStack> load(UUID playerId) {
        List<ItemStack> items = emptyExtraItems();
        Path file = file(playerId);
        if (!Files.exists(file)) return items;

        try {
            CompoundTag root = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            DynamicOps<Tag> ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            for (int i = 0; i < EXTRA_SIZE; i++) {
                Tag tag = root.get("slot" + i);
                if (tag != null) {
                    items.set(i, ItemStack.OPTIONAL_CODEC.parse(ops, tag).result().orElse(ItemStack.EMPTY));
                }
            }
        } catch (IOException ignored) {
        }
        return items;
    }

    public void save(UUID playerId, List<ItemStack> items) {
        try {
            Files.createDirectories(folder);
            CompoundTag root = new CompoundTag();
            RegistryOps<Tag> ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            for (int i = 0; i < Math.min(EXTRA_SIZE, items.size()); i++) {
                ItemStack stack = items.get(i);
                if (!stack.isEmpty()) {
                    String key = "slot" + i;
                    ItemStack.OPTIONAL_CODEC.encodeStart(ops, stack)
                            .result()
                            .ifPresent(tag -> root.put(key, tag));
                }
            }
            NbtIo.writeCompressed(root, file(playerId));
        } catch (IOException ignored) {
        }
    }

    public void saveAll() {
        // Extra ender chest contents are saved when their menu closes.
    }

    private List<ItemStack> emptyExtraItems() {
        List<ItemStack> items = new ArrayList<>(EXTRA_SIZE);
        for (int i = 0; i < EXTRA_SIZE; i++) {
            items.add(ItemStack.EMPTY);
        }
        return items;
    }

    private Path file(UUID playerId) {
        return folder.resolve(playerId + ".dat");
    }
}
