package me.myogoo.packagedmultiblock.integration.appeng;

import me.myogoo.packagedmultiblock.blockentity.AEMultiBlockPackagerBlockEntity;
import me.myogoo.packagedmultiblock.blockentity.MultiBlockPackagerBlockEntity;

import appeng.api.networking.IGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import thelm.packagedauto.api.IPackageRecipeInfo;

import java.util.ArrayList;
import java.util.List;

public final class PMBPackageTransferHelper {
    private PMBPackageTransferHelper() {}

    public static boolean moveOutputToAdjacentMultiBlockPackager(Level level, BlockPos sourcePos, IItemHandlerModifiable source, int outputSlot) {
        if (level == null || source == null || outputSlot >= source.getSlots()) {
            return false;
        }

        ItemStack output = source.getStackInSlot(outputSlot);
        if (output.isEmpty() || MultiBlockPackagerBlockEntity.getValidMultiblockRecipe(output).isEmpty()) {
            return false;
        }

        for (Direction direction : Direction.values()) {
            BlockEntity neighbor = level.getBlockEntity(sourcePos.relative(direction));
            if (!(neighbor instanceof MultiBlockPackagerBlockEntity packager)) {
                continue;
            }

            ItemStack remainder = packager.insertInputPackage(output.copy(), true);
            if (remainder.getCount() >= output.getCount()) {
                continue;
            }

            ItemStack movedRemainder = packager.insertInputPackage(output.copy(), false);
            source.setStackInSlot(outputSlot, movedRemainder);
            return movedRemainder.isEmpty();
        }
        return false;
    }

    public static boolean movePackagesToAdjacentMultiBlockPackager(Level level, BlockPos sourcePos, IPackageRecipeInfo recipe, List<ItemStack> stacks, ItemStack resultStack) {
        if (level == null || stacks.isEmpty()) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            BlockEntity neighbor = level.getBlockEntity(sourcePos.relative(direction));
            if (neighbor instanceof MultiBlockPackagerBlockEntity packager && packager.acceptNetworkPackages(recipe, stacks, resultStack)) {
                return true;
            }
        }
        return false;
    }

    public static boolean movePackagesToAdjacentMultiBlockPackager(Level level, BlockPos sourcePos, IGrid sourceGrid,
                                                                  IPackageRecipeInfo recipe, List<ItemStack> stacks,
                                                                  ItemStack resultStack) {
        if (level == null || sourceGrid == null || stacks.isEmpty()) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            BlockEntity neighbor = level.getBlockEntity(sourcePos.relative(direction));
            if (!(neighbor instanceof AEMultiBlockPackagerBlockEntity packager) || !packager.getMainNode().isActive()
                    || packager.getMainNode().getGrid() != sourceGrid) {
                continue;
            }
            if (packager.acceptNetworkPackages(recipe, stacks, resultStack)) {
                return true;
            }
        }
        return false;
    }

    public static boolean movePackagesToAdjacentMultiBlockPackager(Level level, BlockPos sourcePos, List<ItemStack> stacks) {
        if (level == null || stacks.isEmpty()) {
            return false;
        }
        for (Direction direction : Direction.values()) {
            BlockEntity neighbor = level.getBlockEntity(sourcePos.relative(direction));
            if (!(neighbor instanceof MultiBlockPackagerBlockEntity packager) || !canInsertAll(packager, stacks)) {
                continue;
            }
            for (ItemStack stack : stacks) {
                ItemStack remainder = packager.insertInputPackage(stack.copy(), false);
                if (!remainder.isEmpty()) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    private static boolean canInsertAll(MultiBlockPackagerBlockEntity packager, List<ItemStack> stacks) {
        List<ItemStack> slots = new ArrayList<>(MultiBlockPackagerBlockEntity.INPUT_COUNT);
        for (int slot = MultiBlockPackagerBlockEntity.INPUT_START;
             slot < MultiBlockPackagerBlockEntity.INPUT_START + MultiBlockPackagerBlockEntity.INPUT_COUNT; ++slot) {
            slots.add(packager.getItemHandler().getStackInSlot(slot).copy());
        }
        for (ItemStack stack : stacks) {
            if (!insertIntoSimulatedSlots(slots, stack.copy()).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static ItemStack insertIntoSimulatedSlots(List<ItemStack> slots, ItemStack stack) {
        for (int i = 0; i < slots.size() && !stack.isEmpty(); ++i) {
            ItemStack slotStack = slots.get(i);
            if (slotStack.isEmpty()) {
                int moved = Math.min(stack.getCount(), 64);
                ItemStack movedStack = stack.copy();
                movedStack.setCount(moved);
                slots.set(i, movedStack);
                stack.shrink(moved);
            }
            else if (ItemStack.isSameItemSameComponents(slotStack, stack) && slotStack.getCount() < 64) {
                int moved = Math.min(stack.getCount(), 64 - slotStack.getCount());
                slotStack.grow(moved);
                stack.shrink(moved);
            }
        }
        return stack;
    }
}
