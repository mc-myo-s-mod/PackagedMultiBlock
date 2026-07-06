package me.myogoo.packagedmultiblock.recipe;

import me.myogoo.packagedmultiblock.client.PMBTranslationKey;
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
    public static final Vec3i COLOR_OUTPUT = new Vec3i(128, 224, 128);
    public static final Vec3i COLOR_DISABLED = new Vec3i(64, 64, 64);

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
        return Component.translatable(PMBTranslationKey.Recipe.MULTIBLOCK.key());
    }

    @Override
    public MutableComponent getShortDisplayName() {
        return Component.translatable(PMBTranslationKey.Recipe.MULTIBLOCK_SHORT.key());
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
    public List<ResourceLocation> getJEICategories() {
        return List.of();
    }

    @Override
    public Int2ObjectMap<ItemStack> getRecipeTransferMap(IRecipeSlotsViewWrapper recipeLayoutWrapper) {
        Int2ObjectMap<ItemStack> map = new Int2ObjectOpenHashMap<>();
        List<IRecipeSlotViewWrapper> slotViews = recipeLayoutWrapper.getRecipeSlotViews();
        List<ItemStack> inputs = new ArrayList<>();
        List<ItemStack> outputs = new ArrayList<>();
        for (IRecipeSlotViewWrapper slotView : slotViews) {
            ItemStack stack = getFirstIngredientStack(slotView);
            if (stack.isEmpty()) {
                continue;
            }
            if (slotView.isInput()) {
                addOrMerge(inputs, stack);
            }
            else if (slotView.isOutput()) {
                addOrMerge(outputs, stack);
            }
        }
        for (int i = 0; i < inputs.size() && i < INPUT_SLOT_COUNT; ++i) {
            map.put(i, inputs.get(i));
        }
        if (!outputs.isEmpty()) {
            map.put(RESULT_SLOT, copyOne(outputs.getFirst()));
        }
        return map;
    }

    private static void addOrMerge(List<ItemStack> stacks, ItemStack stack) {
        ItemStack copy = stack.copy();
        for (ItemStack existing : stacks) {
            if (ItemStack.isSameItemSameComponents(existing, copy)) {
                existing.setCount(saturatedAdd(existing.getCount(), copy.getCount()));
                return;
            }
        }
        stacks.add(copy);
    }

    private static ItemStack copyOne(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        return copy;
    }

    private static int saturatedAdd(int left, int right) {
        long result = (long) left + right;
        return result > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) result;
    }

    private static ItemStack getFirstIngredientStack(IRecipeSlotViewWrapper slotView) {
        for (Object ingredient : slotView.getAllIngredients()) {
            ItemStack stack = toStack(ingredient);
            if (!stack.isEmpty()) {
                return stack;
            }
        }
        return toStack(slotView.getDisplayedIngredient().orElse(null));
    }

    private static ItemStack toStack(Object ingredient) {
        ItemStack stack = ingredient instanceof ItemStack item ? item : MiscHelper.INSTANCE.tryMakeVolumePackage(ingredient);
        return stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
    }

    @Override
    public Object getRepresentation() {
        return PMBBlocks.MULTIBLOCK_PACKAGER_ITEM.get().getDefaultInstance();
    }

    @Override
    public Vec3i getSlotColor(int slot) {
        if (slot == RESULT_SLOT) {
            return COLOR_OUTPUT;
        }
        if (!SLOTS.contains(slot)) {
            return COLOR_DISABLED;
        }
        return COLOR;
    }
}
