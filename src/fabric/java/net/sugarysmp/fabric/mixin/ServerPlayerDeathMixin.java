package net.sugarysmp.fabric.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.sugarysmp.BackManager;
import net.sugarysmp.ShardRewards;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerDeathMixin {
    @Inject(method = "die", at = @At("TAIL"))
    private void sugarysmp$awardKillShards(DamageSource source, CallbackInfo ci) {
        BackManager.recordDeath((ServerPlayer) (Object) this);
        ShardRewards.awardPlayerKill((ServerPlayer) (Object) this, source);
    }
}
