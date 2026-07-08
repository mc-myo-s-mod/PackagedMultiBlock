package me.myogoo.packagedmultiblock.mixin;

import me.myogoo.packagedmultiblock.recipe.MultiBlockPackageRecipeType;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import thelm.packagedauto.client.screen.BaseScreen;
import thelm.packagedauto.client.screen.EncoderScreen;
import thelm.packagedauto.slot.FalseCopySlot;

@Mixin(value = BaseScreen.class, remap = false)
public abstract class BaseScreenMultiBlockEncoderMixin {
    @Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ClickType;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void packagedmultiblock$disableOutputAmountScreen(Slot slot, int slotId, int mouseButton, ClickType type, CallbackInfo ci) {
        if (!(slot instanceof FalseCopySlot) || mouseButton != 0 || type == ClickType.QUICK_MOVE || slot.getItem().isEmpty()) {
            return;
        }
        BaseScreen<?> screen = (BaseScreen<?>)(Object)this;
        if (!(screen instanceof EncoderScreen encoderScreen) || !encoderScreen.menu.getCarried().isEmpty()) {
            return;
        }
        if (slot instanceof FalseCopySlot falseCopySlot
                && falseCopySlot.slotIndex == MultiBlockPackageRecipeType.RESULT_SLOT
                && encoderScreen.menu.patternItemHandler.recipeType != null
                && encoderScreen.menu.patternItemHandler.recipeType.getName().equals(MultiBlockPackageRecipeType.NAME)) {
            ci.cancel();
        }
    }
}
