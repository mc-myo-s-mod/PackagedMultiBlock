package me.myogoo.packagedmultiblock.mixin;

import me.myogoo.packagedmultiblock.recipe.MultiBlockPackageRecipeType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import thelm.packagedauto.inventory.EncoderPatternItemHandler;

@Mixin(value = EncoderPatternItemHandler.class, remap = false)
public abstract class EncoderPatternItemHandlerMultiBlockMixin {
    @Inject(method = "onContentsChanged(I)V", at = @At("HEAD"), remap = false)
    private void packagedmultiblock$forceSingleOutputCount(int slot, CallbackInfo ci) {
        EncoderPatternItemHandler handler = (EncoderPatternItemHandler)(Object)this;
        if (slot != MultiBlockPackageRecipeType.RESULT_SLOT || handler.recipeType == null || !handler.recipeType.getName().equals(MultiBlockPackageRecipeType.NAME)) {
            return;
        }
        ItemStack stack = handler.getStackInSlot(slot);
        if (!stack.isEmpty()) {
            stack.setCount(1);
        }
    }
}
