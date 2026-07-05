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
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.block.entity.PackagerBlockEntity;
import thelm.packagedauto.block.entity.UnpackagerBlockEntity;
import thelm.packagedauto.integration.appeng.blockentity.AEPackagingProviderBlockEntity;
import thelm.packagedauto.integration.appeng.recipe.DirectCraftingPatternDetails;
import thelm.packagedauto.integration.appeng.recipe.PackageCraftingPatternDetails;
import thelm.packagedauto.integration.appeng.recipe.RecipeCraftingPatternDetails;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

@Mixin(targets = "thelm.packagedauto.integration.appeng.blockentity.AEPackagingProviderBlockEntity", remap = false)
public abstract class AEPackagingProviderMultiBlockPackagerMixin {
    @Inject(method = "getAvailablePatterns", at = @At("HEAD"), cancellable = true, remap = false)
    private void packagedmultiblock$getAvailablePatterns(CallbackInfoReturnable<List<IPatternDetails>> cir) {
        BlockEntity blockEntity = (BlockEntity) (Object) this;
        List<IPackageRecipeInfo> recipeList = packagedmultiblock$getRecipeList(this);
        if (blockEntity.getLevel() == null || recipeList.stream().noneMatch(AEPackagingProviderMultiBlockPackagerMixin::isMultiblockRecipe)) {
            return;
        }

        AEPackagingProviderBlockEntity provider = (AEPackagingProviderBlockEntity) (Object) this;
        if (!provider.getMainNode().isActive()) {
            cir.setReturnValue(List.of());
            return;
        }

        RegistryAccess registries = blockEntity.getLevel().registryAccess();
        List<IPatternDetails> patterns = new ArrayList<>();
        for (IPackageRecipeInfo recipe : recipeList) {
            if (recipe == null || !recipe.isValid()) {
                continue;
            }
            boolean multiblock = isMultiblockRecipe(recipe);
            if (packagedmultiblock$getBoolean(this, "provideDirect") && !multiblock) {
                patterns.add(new DirectCraftingPatternDetails(recipe, registries));
            }
            if (packagedmultiblock$getBoolean(this, "providePackaging") && !multiblock) {
                recipe.getPatterns().stream()
                        .filter(AEPackagingProviderMultiBlockPackagerMixin::hasPackageInputs)
                        .map(pattern -> new PackageCraftingPatternDetails(pattern, registries))
                        .forEach(patterns::add);
                recipe.getExtraPatterns().stream()
                        .filter(AEPackagingProviderMultiBlockPackagerMixin::hasPackageInputs)
                        .map(pattern -> new PackageCraftingPatternDetails(pattern, registries))
                        .forEach(patterns::add);
            }
            if (packagedmultiblock$getBoolean(this, "provideUnpackaging")) {
                patterns.add(multiblock
                        ? new PMBRecipeCraftingPatternDetails(recipe, blockEntity.getLevel())
                        : new RecipeCraftingPatternDetails(recipe, registries));
            }
        }
        cir.setReturnValue(patterns);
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

    @SuppressWarnings("unchecked")
    private static List<IPackageRecipeInfo> packagedmultiblock$getRecipeList(Object target) {
        Object value = packagedmultiblock$getField(target, "recipeList");
        return value instanceof List<?> list ? (List<IPackageRecipeInfo>) list : List.of();
    }

    private static boolean packagedmultiblock$getBoolean(Object target, String name) {
        Object value = packagedmultiblock$getField(target, name);
        return value instanceof Boolean bool && bool;
    }

    private static Object packagedmultiblock$getField(Object target, String name) {
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            }
            catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
            catch (IllegalAccessException exception) {
                throw new IllegalStateException("Unable to read PackagedAuto field " + name, exception);
            }
        }
        return null;
    }

    private static boolean hasPackageInputs(IPackagePattern pattern) {
        return pattern != null && pattern.getInputs().stream().anyMatch(stack -> stack != null && !stack.isEmpty());
    }

    private static boolean isMultiblockRecipe(IPackageRecipeInfo recipe) {
        return recipe != null && MultiBlockPackageRecipeType.NAME.equals(recipe.getRecipeType().getName());
    }
}
