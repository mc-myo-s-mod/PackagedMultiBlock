package me.myogoo.packagedmultiblock.recipe;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;
import me.myogoo.packagedmultiblock.init.PMBBlocks;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntRBTreeSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.minecraft.core.Vec3i;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.api.IPackageRecipeType;
import thelm.packagedauto.api.IRecipeSlotViewWrapper;
import thelm.packagedauto.api.IRecipeSlotsViewWrapper;
import thelm.packagedauto.util.MiscHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

public final class MultiBlockPackageRecipeType implements IPackageRecipeType {
    public static final MultiBlockPackageRecipeType INSTANCE = new MultiBlockPackageRecipeType();
    public static final ResourceLocation NAME = ResourceLocation.fromNamespaceAndPath(PackagedMultiBlock.MODID, "multiblock");
    public static final int INPUT_SLOT_COUNT = 81;
    public static final int RESULT_SLOT = 81;
    public static final int RESULT_SLOT_COUNT = 1;
    public static final IntSet SLOTS;
    public static final Vec3i COLOR = new Vec3i(112, 112, 150);
    public static final Vec3i COLOR_HIGHLIGHT = new Vec3i(160, 160, 210);

    static {
        SLOTS = new IntRBTreeSet();
        IntStream.range(0, INPUT_SLOT_COUNT + RESULT_SLOT_COUNT).forEachOrdered(SLOTS::add);
    }

    private MultiBlockPackageRecipeType() {}

    @Override
    public ResourceLocation getName() {
        return NAME;
    }

    @Override
    public MutableComponent getDisplayName() {
        return Component.translatable("recipe.packagedmultiblock.multiblock");
    }

    @Override
    public MutableComponent getShortDisplayName() {
        return Component.translatable("recipe.packagedmultiblock.multiblock.short");
    }

    @Override
    public MapCodec<? extends IPackageRecipeInfo> getRecipeInfoMapCodec() {
        return MultiBlockPackageRecipeInfo.MAP_CODEC;
    }

    @Override
    public Codec<? extends IPackageRecipeInfo> getRecipeInfoCodec() {
        return MultiBlockPackageRecipeInfo.CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, ? extends IPackageRecipeInfo> getRecipeInfoStreamCodec() {
        return MultiBlockPackageRecipeInfo.STREAM_CODEC;
    }

    @Override
    public IPackageRecipeInfo generateRecipeInfoFromStacks(List<ItemStack> inputs, List<ItemStack> outputs, Level level) {
        return new MultiBlockPackageRecipeInfo(inputs, outputs);
    }

    @Override
    public IntSet getEnabledSlots() {
        return SLOTS;
    }

    @Override
    public boolean canSetOutput() {
        return true;
    }

    @Override
    public boolean hasMachine() {
        return false;
    }

    @Override
    public boolean hasCraftingRemainingItem() {
        return false;
    }

    @Override
    public Int2ObjectMap<ItemStack> getRecipeTransferMap(IRecipeSlotsViewWrapper recipeLayoutWrapper) {
        Int2ObjectMap<ItemStack> map = new Int2ObjectOpenHashMap<>();
        List<IRecipeSlotViewWrapper> slotViews = recipeLayoutWrapper.getRecipeSlotViews();
        List<ItemStack> input = new ArrayList<>();
        List<ItemStack> output = new ArrayList<>();
        for (IRecipeSlotViewWrapper slotView : slotViews) {
            Object displayed = slotView.getDisplayedIngredient().orElse(null);
            ItemStack stack = displayed instanceof ItemStack item ? item : MiscHelper.INSTANCE.tryMakeVolumePackage(displayed);
            if (!stack.isEmpty()) {
                if (slotView.isInput()) {
                    input.add(stack);
                }
                else if (slotView.isOutput()) {
                    output.add(stack);
                }
            }
        }
        input = MiscHelper.INSTANCE.condenseStacks(input);
        output = MiscHelper.INSTANCE.condenseStacks(output, true);
        for (int i = 0; i < input.size() && i < INPUT_SLOT_COUNT; ++i) {
            map.put(i, input.get(i));
        }
        if (!output.isEmpty()) {
            map.put(RESULT_SLOT, output.getFirst());
        }
        return map;
    }

    @Override
    public Object getRepresentation() {
        return PMBBlocks.MULTIBLOCK_PACKAGER_ITEM.get().getDefaultInstance();
    }

    @Override
    public Vec3i getSlotColor(int slot) {
        return slot == RESULT_SLOT ? COLOR_HIGHLIGHT : COLOR;
    }
}
