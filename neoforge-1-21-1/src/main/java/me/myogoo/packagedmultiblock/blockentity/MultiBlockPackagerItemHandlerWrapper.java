package me.myogoo.packagedmultiblock.blockentity;

import java.util.stream.IntStream;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.inventory.SidedItemHandlerWrapper;

public class MultiBlockPackagerItemHandlerWrapper extends SidedItemHandlerWrapper<MultiBlockPackagerItemHandler> {
    private static final int[] SLOTS = IntStream.rangeClosed(
            MultiBlockPackagerBlockEntity.INPUT_START,
            MultiBlockPackagerBlockEntity.OUTPUT_SLOT).toArray();

    public MultiBlockPackagerItemHandlerWrapper(MultiBlockPackagerItemHandler itemHandler, Direction direction) {
        super(itemHandler, direction);
    }

    @Override
    public int[] getSlotsForDirection(Direction direction) {
        return SLOTS;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, Direction direction) {
        return slot >= MultiBlockPackagerBlockEntity.INPUT_START
                && slot < MultiBlockPackagerBlockEntity.INPUT_START + MultiBlockPackagerBlockEntity.INPUT_COUNT;
    }

    @Override
    public boolean canExtractItem(int slot, Direction direction) {
        return slot == MultiBlockPackagerBlockEntity.OUTPUT_SLOT;
    }
}
