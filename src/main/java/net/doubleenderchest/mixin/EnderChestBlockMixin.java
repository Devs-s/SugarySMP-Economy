package com.kasetoatz.doubleenderchest.mixin;

import net.minecraft.class_1270;
import net.minecraft.class_1707;
import net.minecraft.class_2336;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin({class_2336.class})
public class EnderChestBlockMixin {
   @ModifyArg(
      method = {"method_55766(Lnet/minecraft/class_2680;Lnet/minecraft/class_1937;Lnet/minecraft/class_2338;Lnet/minecraft/class_1657;Lnet/minecraft/class_3965;)Lnet/minecraft/class_1269;"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/class_747;<init>(Lnet/minecraft/class_1270;Lnet/minecraft/class_2561;)V",
   ordinal = 0
)
   )
   public class_1270 size(class_1270 original) {
      return (syncId, playerInventory, player) -> class_1707.method_19247(syncId, playerInventory, player.method_7274());
   }
}
