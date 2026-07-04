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
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.api.PatternType;
import thelm.packagedauto.component.PackagedAutoDataComponents;
import thelm.packagedauto.util.MiscHelper;

@Mixin(targets = "thelm.packagedauto.integration.appeng.recipe.PackagePatternDetailsDecoder", remap = false)
public abstract class PackagePatternDetailsDecoderMultiBlockMixin {
    @Inject(
            method = "decodePattern(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;)Lappeng/api/crafting/IPatternDetails;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false)
    private void packagedmultiblock$decodeRecipeAsPmbPackage(ItemStack what, Level level, CallbackInfoReturnable<IPatternDetails> cir) {
        if (!MiscHelper.INSTANCE.isPackage(what)
                || !what.has(PackagedAutoDataComponents.PATTERN_TYPE)
                || what.get(PackagedAutoDataComponents.PATTERN_TYPE) != PatternType.RECIPE) {
            return;
        }
        IPackageRecipeInfo recipe = what.get(PackagedAutoDataComponents.RECIPE);
        if (recipe != null
                && recipe.isCraftable()
                && MultiBlockPackageRecipeType.NAME.equals(recipe.getRecipeType().getName())) {
            cir.setReturnValue(new PMBRecipeCraftingPatternDetails(recipe, level));
        }
    }
}
