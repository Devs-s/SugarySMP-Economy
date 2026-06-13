package net.sugarysmp;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.Result;
import net.sugarysmp.client.SugarySMPForgeClient;

@Mod(SugarySMP.MOD_ID)
public final class SugarySMP {
    public static final String MOD_ID = "sugarysmp";

    public SugarySMP() {
        RegisterCommandsEvent.BUS.addListener(event -> SugaryCommands.register(event.getDispatcher()));
        AnvilUpdateEvent.BUS.addListener(event -> {
            net.minecraft.world.item.ItemStack output = UnsafeEnchanting.combineAnvil(
                    event.getLeft(), event.getRight(), event.getName());
            if (!output.isEmpty()) {
                event.setOutput(output);
                event.setCost(1);
                event.setMaterialCost(1);
            }
        });
        TickEvent.ServerTickEvent.Post.BUS.addListener(event -> {
            if (event.server().getTickCount() % 20 == 0) {
                AfkManager.tick(event.server());
                AutoSellManager.tick(event.server());
                AuctionExpiryManager.tick(event.server());
                BalanceHudSync.syncAll(event.server());
                ServerHudManager.tick(event.server());
                ServerChunkPreloadManager.tick(event.server());
            }
        });
        LivingDeathEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer victim) {
                BackManager.recordDeath(victim);
                ShardRewards.awardPlayerKill(victim, event.getSource());
            }
        });
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                BalanceHudSync.sync(player);
                AuctionExpiryManager.deliver(player);
            }
        });
        PlayerInteractEvent.RightClickBlock.BUS.addListener(event -> {
            if (event.getHand() != InteractionHand.MAIN_HAND) return;
            if (!(event.getEntity() instanceof ServerPlayer player)) return;
            if (!event.getLevel().getBlockState(event.getPos()).is(Blocks.ENDER_CHEST)) return;

            VaultMenu.open(player);
            event.setUseBlock(Result.DENY);
            event.setUseItem(Result.DENY);
            event.setCancellationResult(InteractionResult.SUCCESS_SERVER);
        });
        ServerStoppingEvent.BUS.addListener(event -> SugaryServices.saveAll());
        if (FMLEnvironment.dist == Dist.CLIENT) {
            SugarySMPForgeClient.init();
        }
    }
}
