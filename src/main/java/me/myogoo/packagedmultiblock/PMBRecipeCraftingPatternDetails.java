package me.myogoo.packagedmultiblock;

import appeng.api.stacks.GenericStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.integration.appeng.recipe.RecipeCraftingPatternDetails;

import java.util.List;

public class PMBRecipeCraftingPatternDetails extends RecipeCraftingPatternDetails {
    private final List<GenericStack> pmbOutputs;

    public PMBRecipeCraftingPatternDetails(IPackageRecipeInfo recipe, Level level) {
        super(recipe, level.registryAccess());
        ResourceLocation multiblockId = MultiBlockPackagerBlockEntity.resolveMultiblockId(level, recipe).orElse(null);
        ItemStack output = PMBPackageItem.makePackage(recipe, 0, multiblockId);
        pmbOutputs = List.of(GenericStack.fromItemStack(output));
    }

    @Override
    public List<GenericStack> getOutputs() {
        return pmbOutputs;
    }

    public List<ItemStack> getPackageInputs() {
        return recipe.getPatterns().stream()
                .map(IPackagePattern::getOutput)
                .toList();
    }
}
