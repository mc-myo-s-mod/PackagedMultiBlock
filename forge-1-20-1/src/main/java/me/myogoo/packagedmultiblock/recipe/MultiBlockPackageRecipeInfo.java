package me.myogoo.packagedmultiblock.recipe;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.api.IPackageRecipeType;
import thelm.packagedauto.util.MiscHelper;
import thelm.packagedauto.util.PackagePattern;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MultiBlockPackageRecipeInfo implements IPackageRecipeInfo {
    private final List<ItemStack> input = new ArrayList<>();
    private final List<ItemStack> output = new ArrayList<>();
    private final List<IPackagePattern> patterns = new ArrayList<>();

    public MultiBlockPackageRecipeInfo() {}

    public MultiBlockPackageRecipeInfo(List<ItemStack> inputs, List<ItemStack> outputs) {
        generateFromStacks(inputs, outputs, null);
    }

    @Override
    public void load(CompoundTag nbt) {
        MiscHelper.INSTANCE.loadAllItems(nbt.getList("Input", 10), input);
        MiscHelper.INSTANCE.loadAllItems(nbt.getList("Output", 10), output);
        rebuildPatterns();
    }

    @Override
    public void save(CompoundTag nbt) {
        ListTag inputTag = MiscHelper.INSTANCE.saveAllItems(new ListTag(), input);
        nbt.put("Input", inputTag);
        ListTag outputTag = MiscHelper.INSTANCE.saveAllItems(new ListTag(), output);
        nbt.put("Output", outputTag);
    }

    @Override
    public IPackageRecipeType getRecipeType() {
        return MultiBlockPackageRecipeType.INSTANCE;
    }

    @Override
    public boolean isValid() {
        return !input.isEmpty() && !output.isEmpty();
    }

    @Override
    public List<IPackagePattern> getPatterns() {
        return Collections.unmodifiableList(patterns);
    }

    @Override
    public List<ItemStack> getInputs() {
        return Collections.unmodifiableList(input);
    }

    @Override
    public List<ItemStack> getOutputs() {
        return Collections.unmodifiableList(output);
    }

    @Override
    public void generateFromStacks(List<ItemStack> inputs, List<ItemStack> outputs, Level level) {
        input.clear();
        input.addAll(MiscHelper.INSTANCE.condenseStacks(inputs));
        output.clear();
        output.addAll(limitOutputsToResultSlot(outputs));
        rebuildPatterns();
    }

    private static List<ItemStack> limitOutputsToResultSlot(List<ItemStack> outputs) {
        for (ItemStack candidate : outputs) {
            if (!candidate.isEmpty()) {
                return List.of(copyOne(candidate));
            }
        }
        return List.of();
    }

    private static ItemStack copyOne(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }

    private void rebuildPatterns() {
        patterns.clear();
        for (int i = 0; i * 9 < input.size(); ++i) {
            patterns.add(new PackagePattern(this, i, true));
        }
    }

    @Override
    public Int2ObjectMap<ItemStack> getEncoderStacks() {
        Int2ObjectMap<ItemStack> map = new Int2ObjectOpenHashMap<>();
        for (int i = 0; i < input.size(); ++i) {
            map.put(i, input.get(i));
        }
        if (!output.isEmpty()) {
            map.put(MultiBlockPackageRecipeType.RESULT_SLOT, output.get(0));
        }
        return map;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof MultiBlockPackageRecipeInfo other) {
            return MiscHelper.INSTANCE.recipeEquals(this, null, other, null);
        }
        return false;
    }

    @Override
    public int hashCode() {
        return MiscHelper.INSTANCE.recipeHashCode(this, null);
    }
}
