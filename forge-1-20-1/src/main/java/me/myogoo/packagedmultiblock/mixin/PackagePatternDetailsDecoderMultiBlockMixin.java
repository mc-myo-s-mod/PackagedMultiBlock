package me.myogoo.packagedmultiblock.mixin;

import appeng.api.crafting.IPatternDetails;
import me.myogoo.packagedmultiblock.recipe.MultiBlockPackageRecipeType;
import me.myogoo.packagedmultiblock.integration.appeng.PMBRecipeCraftingPatternDetails;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import thelm.packagedauto.api.IPackageItem;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.api.PatternType;

@Mixin(targets = "thelm.packagedauto.integration.appeng.recipe.PackagePatternDetailsDecoder", remap = false)
public abstract class PackagePatternDetailsDecoderMultiBlockMixin {
    @Inject(
            method = "decodePattern(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Z)Lappeng/api/crafting/IPatternDetails;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false)
    private void packagedmultiblock$decodeRecipeAsPmbPackage(ItemStack what, Level level, boolean tryRecovery, CallbackInfoReturnable<IPatternDetails> cir) {
        if (!(what.getItem() instanceof IPackageItem packageItem) || packageItem.getPatternType(what) != PatternType.RECIPE) {
            return;
        }
        IPackageRecipeInfo recipe = packageItem.getRecipeInfo(what);
        if (recipe != null
                && recipe.isCraftable()
                && MultiBlockPackageRecipeType.NAME.equals(recipe.getRecipeType().getName())) {
            cir.setReturnValue(new PMBRecipeCraftingPatternDetails(recipe, level));
        }
    }
}
