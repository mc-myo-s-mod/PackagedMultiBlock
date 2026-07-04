package me.myogoo.packagedmultiblock.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.api.IPackageRecipeType;
import thelm.packagedauto.util.MiscHelper;
import thelm.packagedauto.util.PackagePattern;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MultiBlockPackageRecipeInfo implements IPackageRecipeInfo {
    public static final MapCodec<MultiBlockPackageRecipeInfo> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ItemStack.CODEC.orElse(ItemStack.EMPTY).sizeLimitedListOf(MultiBlockPackageRecipeType.INPUT_SLOT_COUNT).fieldOf("input").forGetter(IPackageRecipeInfo::getInputs),
            MiscHelper.LARGE_ITEM_CODEC.orElse(ItemStack.EMPTY).sizeLimitedListOf(MultiBlockPackageRecipeType.RESULT_SLOT_COUNT).fieldOf("output").forGetter(IPackageRecipeInfo::getOutputs))
            .apply(instance, MultiBlockPackageRecipeInfo::new));

    public static final Codec<MultiBlockPackageRecipeInfo> CODEC = MAP_CODEC.codec();

    public static final StreamCodec<RegistryFriendlyByteBuf, MultiBlockPackageRecipeInfo> STREAM_CODEC = StreamCodec.composite(
            ItemStack.LIST_STREAM_CODEC, IPackageRecipeInfo::getInputs,
            ItemStack.LIST_STREAM_CODEC, IPackageRecipeInfo::getOutputs,
            MultiBlockPackageRecipeInfo::new);

    private final List<ItemStack> input;
    private final List<ItemStack> output;
    private final List<IPackagePattern> patterns = new ArrayList<>();

    public MultiBlockPackageRecipeInfo(List<ItemStack> inputs, List<ItemStack> outputs) {
        input = MiscHelper.INSTANCE.condenseStacks(inputs);
        output = limitOutputsToResultSlot(outputs);
        for (int i = 0; i * 9 < input.size(); ++i) {
            patterns.add(new PackagePattern(this, i, true));
        }
    }

    private static List<ItemStack> limitOutputsToResultSlot(List<ItemStack> outputs) {
        for (ItemStack output : outputs) {
            if (!output.isEmpty()) {
                return List.of(copyOne(output));
            }
        }
        return List.of();
    }

    private static ItemStack copyOne(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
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
    public Int2ObjectMap<ItemStack> getEncoderStacks() {
        Int2ObjectMap<ItemStack> map = new Int2ObjectOpenHashMap<>();
        for (int i = 0; i < input.size(); ++i) {
            map.put(i, input.get(i));
        }
        if (!output.isEmpty()) {
            map.put(MultiBlockPackageRecipeType.RESULT_SLOT, output.getFirst());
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
