package me.myogoo.packagedmultiblock.mixin;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IManagedGridNode;
import me.myogoo.packagedmultiblock.recipe.MultiBlockPackageRecipeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.block.entity.PackagingProviderBlockEntity;
import thelm.packagedauto.integration.appeng.recipe.DirectCraftingPatternDetails;
import thelm.packagedauto.integration.appeng.recipe.PackageCraftingPatternDetails;
import thelm.packagedauto.integration.appeng.recipe.RecipeCraftingPatternDetails;

import java.util.ArrayList;
import java.util.List;

@Mixin(targets = "thelm.packagedauto.integration.appeng.blockentity.AEPackagingProviderBlockEntity", remap = false)
public abstract class AEPackagingProviderMultiBlockPackagerMixin extends PackagingProviderBlockEntity {
    public AEPackagingProviderMultiBlockPackagerMixin(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Shadow(remap = false)
    public abstract IManagedGridNode getMainNode();

    @Inject(method = "getAvailablePatterns", at = @At("HEAD"), cancellable = true, remap = false)
    private void packagedmultiblock$getAvailablePatterns(CallbackInfoReturnable<List<IPatternDetails>> cir) {
        List<IPackageRecipeInfo> recipes = recipeList == null ? List.of() : recipeList;
        if (getLevel() == null || recipes.stream().noneMatch(AEPackagingProviderMultiBlockPackagerMixin::isMultiblockRecipe)) {
            return;
        }

        if (!getMainNode().isActive()) {
            cir.setReturnValue(List.of());
            return;
        }

        RegistryAccess registries = getLevel().registryAccess();
        List<IPatternDetails> patterns = new ArrayList<>();
        for (IPackageRecipeInfo recipe : recipes) {
            if (recipe == null || !recipe.isValid()) {
                continue;
            }
            boolean multiblock = isMultiblockRecipe(recipe);
            if (provideDirect && !multiblock) {
                patterns.add(new DirectCraftingPatternDetails(recipe, registries));
            }
            if (providePackaging) {
                recipe.getPatterns().stream()
                        .filter(AEPackagingProviderMultiBlockPackagerMixin::hasPackageInputs)
                        .map(pattern -> new PackageCraftingPatternDetails(pattern, registries))
                        .forEach(patterns::add);
                recipe.getExtraPatterns().stream()
                        .filter(AEPackagingProviderMultiBlockPackagerMixin::hasPackageInputs)
                        .map(pattern -> new PackageCraftingPatternDetails(pattern, registries))
                        .forEach(patterns::add);
            }
            if (provideUnpackaging && !multiblock) {
                patterns.add(new RecipeCraftingPatternDetails(recipe, registries));
            }
        }
        cir.setReturnValue(patterns);
    }

    private static boolean hasPackageInputs(IPackagePattern pattern) {
        return pattern != null && pattern.getInputs().stream().anyMatch(stack -> stack != null && !stack.isEmpty());
    }

    private static boolean isMultiblockRecipe(IPackageRecipeInfo recipe) {
        return recipe != null && MultiBlockPackageRecipeType.NAME.equals(recipe.getRecipeType().getName());
    }
}
