package com.kasetoatz.doubleenderchest.mixin;

import net.minecraft.class_1730;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin({class_1730.class})
public class EnderChestInventoryMixin {
   @ModifyConstant(
      method = {"<init>()V"},
      constant = {@Constant(
   intValue = 27
)}
   )
   private static int size(int original) {
      return 54;
   }
}
