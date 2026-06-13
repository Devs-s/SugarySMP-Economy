package net.sugarysmp.fabric.mixin;

import net.minecraft.server.MinecraftServer;
import net.sugarysmp.AfkManager;
import net.sugarysmp.AuctionExpiryManager;
import net.sugarysmp.AutoSellManager;
import net.sugarysmp.BalanceHudSync;
import net.sugarysmp.ServerChunkPreloadManager;
import net.sugarysmp.ServerHudManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Inject(method = "tickServer", at = @At("TAIL"))
    private void sugarysmp$syncBalanceHud(BooleanSupplier haveTime, CallbackInfo ci) {
        MinecraftServer server = (MinecraftServer) (Object) this;
        if (server.getTickCount() % 20 == 0) {
            AfkManager.tick(server);
            AutoSellManager.tick(server);
            AuctionExpiryManager.tick(server);
            BalanceHudSync.syncAll(server);
            ServerHudManager.tick(server);
            ServerChunkPreloadManager.tick(server);
        }
    }
}
