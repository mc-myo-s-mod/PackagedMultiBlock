package me.myogoo.packagedmultiblock.integration.immersiveengineering;

import blusunrize.immersiveengineering.api.multiblocks.MultiblockHandler;
import blusunrize.immersiveengineering.common.blocks.multiblocks.IEMultiblocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class IERecipeHelper {
    private static boolean initialized;

    public static Optional<MultiblockHandler.IMultiblock> findMultiblock(ResourceLocation id) {
        ensureInitialized();
        return IEMultiblocks.IE_MULTIBLOCKS.stream()
                .filter(multiblock -> id.equals(multiblock.getUniqueName()))
                .findFirst();
    }

    public static List<ItemStack> getCondensedIngredients(Level level, ResourceLocation id) {
        return findMultiblock(id)
                .map(multiblock -> getCondensedIngredients(level, multiblock))
                .orElseGet(List::of);
    }

    public static List<ItemStack> getCondensedIngredients(Level level, MultiblockHandler.IMultiblock multiblock) {
        Map<ItemKey, Integer> counts = new LinkedHashMap<>();
        for (StructureTemplate.StructureBlockInfo info : multiblock.getStructure(level)) {
            Block block = info.state().getBlock();
            ItemStack stack = new ItemStack(block.asItem());
            if (stack.isEmpty()) {
                continue;
            }
            ItemKey key = new ItemKey(stack.getItem().builtInRegistryHolder().key().location());
            counts.merge(key, 1, Integer::sum);
        }
        List<ItemStack> result = new ArrayList<>();
        counts.entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().id().toString()))
                .forEach(entry -> {
                    ItemStack stack = entry.getKey().toStack();
                    stack.setCount(entry.getValue());
                    result.add(stack);
                });
        return result;
    }

    public static Optional<MultiblockHandler.IMultiblock> findMatchingMultiblock(Level level, List<ItemStack> inputs) {
        ensureInitialized();
        Map<ItemKey, Integer> targetCounts = toCounts(inputs);
        if (targetCounts.isEmpty()) {
            return Optional.empty();
        }
        return IEMultiblocks.IE_MULTIBLOCKS.stream()
                .filter(multiblock -> toCounts(getCondensedIngredients(level, multiblock)).equals(targetCounts))
                .findFirst();
    }

    private static Map<ItemKey, Integer> toCounts(List<ItemStack> stacks) {
        Map<ItemKey, Integer> counts = new LinkedHashMap<>();
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            Item item = stack.getItem();
            ItemKey key = new ItemKey(item.builtInRegistryHolder().key().location());
            counts.merge(key, stack.getCount(), Integer::sum);
        }
        return counts;
    }

    private static synchronized void ensureInitialized() {
        if (!initialized) {
            IEMultiblocks.init();
            initialized = true;
        }
    }

    private record ItemKey(ResourceLocation id) {
        ItemStack toStack() {
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
            return new ItemStack(item);
        }
    }

    private IERecipeHelper() {}
}
