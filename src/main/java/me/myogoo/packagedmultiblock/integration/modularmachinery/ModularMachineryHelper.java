package me.myogoo.packagedmultiblock.integration.modularmachinery;

import me.myogoo.packagedmultiblock.PackagedMultiBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ModularMachineryHelper {
    private static final String MODID = "modular_machinery_reborn";
    private static final String ROOT_CLASS = "es.degrassi.mmreborn.ModularMachineryReborn";
    private static final String STRUCTURE_CLASS = "es.degrassi.mmreborn.api.Structure";

    public static Optional<ResourceLocation> findMachineByOutput(ItemStack output) {
        if (output.isEmpty() || !isLoaded()) {
            return Optional.empty();
        }
        Item outputItem = output.getItem();
        for (Map.Entry<ResourceLocation, Object> entry : getMachineBlocks().entrySet()) {
            Object blockObject = entry.getValue();
            if (blockObject instanceof Block block && outputItem == block.asItem()) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    public static Optional<ResourceLocation> findMatchingMachine(List<ItemStack> inputs) {
        if (!isLoaded()) {
            return Optional.empty();
        }
        Map<ItemKey, Integer> targetCounts = toCounts(inputs);
        if (targetCounts.isEmpty()) {
            return Optional.empty();
        }
        for (Map.Entry<ResourceLocation, Object> entry : getMachines().entrySet()) {
            Map<ItemKey, Integer> machineCounts = toCounts(getMachineStacks(entry.getValue()));
            if (targetCounts.equals(machineCounts)) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    public static boolean placeMachine(ResourceLocation id, ServerLevel level, ServerPlayer player, BlockPos origin) {
        if (!isLoaded()) {
            return false;
        }
        Object machine = getMachines().get(id);
        Object blockObject = getMachineBlocks().get(id);
        if (machine == null || !(blockObject instanceof Block controllerBlock)) {
            return false;
        }
        BlockState existing = level.getBlockState(origin);
        if (!existing.canBeReplaced()) {
            return false;
        }

        BlockState controllerState = controllerBlock.defaultBlockState();
        if (controllerState.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            controllerState = controllerState.setValue(BlockStateProperties.HORIZONTAL_FACING, player.getDirection().getOpposite());
        }
        level.setBlockAndUpdate(origin, controllerState);

        try {
            Class<?> structureClass = Class.forName(STRUCTURE_CLASS);
            Method place = structureClass.getMethod(
                    "place",
                    machine.getClass(),
                    BlockPos.class,
                    net.minecraft.world.level.Level.class,
                    boolean.class,
                    ServerPlayer.class,
                    boolean.class);
            place.invoke(null, machine, origin, level, player.isCreative(), player, false);
            return true;
        }
        catch (ReflectiveOperationException | LinkageError error) {
            level.removeBlock(origin, false);
            PackagedMultiBlock.LOGGER.warn("Failed to place Modular Machinery machine {}", id, error);
            return false;
        }
    }

    private static boolean isLoaded() {
        return ModList.get().isLoaded(MODID);
    }

    private static Map<ResourceLocation, Object> getMachines() {
        return getResourceLocationMap("MACHINES");
    }

    private static Map<ResourceLocation, Object> getMachineBlocks() {
        return getResourceLocationMap("MACHINES_BLOCK");
    }

    private static Map<ResourceLocation, Object> getResourceLocationMap(String fieldName) {
        try {
            Class<?> root = Class.forName(ROOT_CLASS);
            Field field = root.getField(fieldName);
            Object value = field.get(null);
            if (!(value instanceof Map<?, ?> map)) {
                return Map.of();
            }
            Map<ResourceLocation, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() instanceof ResourceLocation id && entry.getValue() != null) {
                    result.put(id, entry.getValue());
                }
            }
            return result;
        }
        catch (ReflectiveOperationException | LinkageError error) {
            return Map.of();
        }
    }

    private static List<ItemStack> getMachineStacks(Object machine) {
        try {
            Method getStacks = machine.getClass().getMethod("getStacks");
            Object value = getStacks.invoke(machine);
            if (!(value instanceof List<?> rows)) {
                return List.of();
            }
            return rows.stream()
                    .filter(List.class::isInstance)
                    .map(List.class::cast)
                    .filter(row -> !row.isEmpty())
                    .map(row -> row.getFirst())
                    .filter(ItemStack.class::isInstance)
                    .map(ItemStack.class::cast)
                    .filter(stack -> !stack.isEmpty())
                    .map(ItemStack::copy)
                    .toList();
        }
        catch (ReflectiveOperationException | LinkageError error) {
            return List.of();
        }
    }

    private static Map<ItemKey, Integer> toCounts(List<ItemStack> stacks) {
        Map<ItemKey, Integer> counts = new LinkedHashMap<>();
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            ResourceLocation id = stack.getItem().builtInRegistryHolder().key().location();
            counts.merge(new ItemKey(id), stack.getCount(), Integer::sum);
        }
        return counts;
    }

    private record ItemKey(ResourceLocation id) {}

    private ModularMachineryHelper() {}
}
