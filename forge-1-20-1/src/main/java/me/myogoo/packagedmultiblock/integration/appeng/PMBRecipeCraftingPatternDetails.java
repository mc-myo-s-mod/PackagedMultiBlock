package me.myogoo.packagedmultiblock.integration.appeng;

import me.myogoo.packagedmultiblock.blockentity.MultiBlockPackagerBlockEntity;
import me.myogoo.packagedmultiblock.item.PMBPackageItem;

import appeng.api.stacks.GenericStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.integration.appeng.recipe.RecipeCraftingPatternDetails;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class PMBRecipeCraftingPatternDetails extends RecipeCraftingPatternDetails {
    private final ItemStack pmbOutput;
    private final GenericStack[] pmbOutputs;

    public PMBRecipeCraftingPatternDetails(IPackageRecipeInfo recipe, Level level) {
        super(recipe);
        ResourceLocation multiblockId = MultiBlockPackagerBlockEntity.resolveMultiblockId(level, recipe).orElse(null);
        pmbOutput = PMBPackageItem.makePackage(recipe, 0, multiblockId);
        pmbOutputs = new GenericStack[] {GenericStack.fromItemStack(pmbOutput)};
    }

    @Override
    public GenericStack[] getOutputs() {
        return pmbOutputs;
    }

    public List<ItemStack> getPackageInputs() {
        return recipe.getPatterns().stream()
                .map(IPackagePattern::getOutput)
                .toList();
    }

    public ItemStack getOutputPackage() {
        return pmbOutput.copy();
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof PMBRecipeCraftingPatternDetails other && recipe.equals(other.recipe) && Arrays.equals(pmbOutputs, other.pmbOutputs);
    }

    @Override
    public int hashCode() {
        return Objects.hash(PMBRecipeCraftingPatternDetails.class, recipe, Arrays.hashCode(pmbOutputs));
    }
}
