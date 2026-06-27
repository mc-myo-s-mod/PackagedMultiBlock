package me.myogoo.packagedmultiblock.mixin;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.config.PowerUnit;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.stacks.KeyCounter;
import me.myogoo.packagedmultiblock.recipe.MultiBlockPackageRecipeType;
import me.myogoo.packagedmultiblock.integration.appeng.PMBPackageTransferHelper;
import me.myogoo.packagedmultiblock.integration.appeng.PMBRecipeCraftingPatternDetails;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.block.entity.PackagerBlockEntity;
import thelm.packagedauto.block.entity.UnpackagerBlockEntity;
import thelm.packagedauto.integration.appeng.blockentity.AEPackagingProviderBlockEntity;
import thelm.packagedauto.integration.appeng.recipe.RecipeCraftingPatternDetails;

import java.util.ArrayList;
import java.util.List;

@Mixin(targets = "thelm.packagedauto.integration.appeng.blockentity.AEPackagingProviderBlockEntity", remap = false)
public abstract class AEPackagingProviderMultiBlockPackagerMixin {
    @Inject(method = "sendPackaging", at = @At("HEAD"), cancellable = true, remap = false)
    private void packagedmultiblock$sendPackagingToMultiBlockPackager(CallbackInfo ci) {
        AEPackagingProviderBlockEntity provider = (AEPackagingProviderBlockEntity) (Object) this;
        BlockEntity blockEntity = (BlockEntity) (Object) this;
        if (provider.currentPattern != null && PMBPackageTransferHelper.movePackagesToAdjacentMultiBlockPackager(
                blockEntity.getLevel(), blockEntity.getBlockPos(), List.of(provider.currentPattern.getOutput()))) {
            provider.currentPattern = null;
            ci.cancel();
        }
    }

    @Inject(method = "getAvailablePatterns", at = @At("RETURN"), cancellable = true, remap = false)
    private void packagedmultiblock$replaceRecipeOutputs(CallbackInfoReturnable<List<IPatternDetails>> cir) {
        BlockEntity blockEntity = (BlockEntity) (Object) this;
        if (blockEntity.getLevel() == null || cir.getReturnValue().isEmpty()) {
            return;
        }
        boolean changed = false;
        List<IPatternDetails> patterns = new ArrayList<>(cir.getReturnValue().size());
        for (IPatternDetails details : cir.getReturnValue()) {
            if (details instanceof RecipeCraftingPatternDetails recipeDetails && isMultiblockRecipe(recipeDetails.recipe)) {
                patterns.add(new PMBRecipeCraftingPatternDetails(recipeDetails.recipe, blockEntity.getLevel()));
                changed = true;
            }
            else {
                patterns.add(details);
            }
        }
        if (changed) {
            cir.setReturnValue(patterns);
        }
    }

    @Inject(method = "pushPattern", at = @At("HEAD"), cancellable = true, remap = false)
    private void packagedmultiblock$pushRecipeToMultiBlockPackager(IPatternDetails patternDetails, KeyCounter[] inputHolder,
                                                                    CallbackInfoReturnable<Boolean> cir) {
        if (!(patternDetails instanceof PMBRecipeCraftingPatternDetails pmbDetails)) {
            return;
        }
        AEPackagingProviderBlockEntity provider = (AEPackagingProviderBlockEntity) (Object) this;
        BlockEntity blockEntity = (BlockEntity) (Object) this;
        cir.setReturnValue(false);
        if (!provider.getMainNode().isActive() || provider.isBusy()) {
            return;
        }

        IEnergyService energyService = provider.getMainNode().getGrid().getEnergyService();
        double conversion = PowerUnit.FE.convertTo(PowerUnit.AE, 1);
        double request = (PackagerBlockEntity.energyReq * 2 + UnpackagerBlockEntity.energyUsage) * conversion;
        if (request - energyService.extractAEPower(request, Actionable.SIMULATE, PowerMultiplier.CONFIG) > 0.0001) {
            return;
        }
        if (PMBPackageTransferHelper.movePackagesToAdjacentMultiBlockPackager(
                blockEntity.getLevel(), blockEntity.getBlockPos(), provider.getMainNode().getGrid(),
                pmbDetails.recipe, pmbDetails.getPackageInputs(), pmbDetails.getOutputPackage())) {
            energyService.extractAEPower(request, Actionable.MODULATE, PowerMultiplier.CONFIG);
            cir.setReturnValue(true);
        }
    }

    private static boolean isMultiblockRecipe(IPackageRecipeInfo recipe) {
        return recipe != null && MultiBlockPackageRecipeType.NAME.equals(recipe.getRecipeType().getName());
    }
}
