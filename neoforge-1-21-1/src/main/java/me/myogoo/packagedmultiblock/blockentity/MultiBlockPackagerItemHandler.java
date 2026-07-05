package me.myogoo.packagedmultiblock.blockentity;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import thelm.packagedauto.inventory.BaseItemHandler;

public class MultiBlockPackagerItemHandler extends BaseItemHandler<MultiBlockPackagerBlockEntity> {
    public MultiBlockPackagerItemHandler(MultiBlockPackagerBlockEntity blockEntity) {
        super(blockEntity, 12);
    }

    @Override
    protected void onContentsChanged(int slot) {
        super.onContentsChanged(slot);
        if (blockEntity != null && (slot < MultiBlockPackagerBlockEntity.INPUT_START + MultiBlockPackagerBlockEntity.INPUT_COUNT
                || slot == MultiBlockPackagerBlockEntity.HOLDER_SLOT)) {
            blockEntity.tryConvert();
        }
        if (blockEntity != null && slot == MultiBlockPackagerBlockEntity.HOLDER_SLOT) {
            blockEntity.onRecipeHolderChanged();
        }
    }

    @Override
    public int getSlotLimit(int slot) {
        return slot == MultiBlockPackagerBlockEntity.HOLDER_SLOT ? 1 : 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        if (slot >= MultiBlockPackagerBlockEntity.INPUT_START
                && slot < MultiBlockPackagerBlockEntity.INPUT_START + MultiBlockPackagerBlockEntity.INPUT_COUNT) {
            return MultiBlockPackagerBlockEntity.getValidMultiblockRecipe(stack).isPresent();
        }
        if (slot == MultiBlockPackagerBlockEntity.HOLDER_SLOT) {
            return MultiBlockPackagerBlockEntity.isValidRecipeHolder(stack);
        }
        if (slot == MultiBlockPackagerBlockEntity.CHARGE_SLOT) {
            return stack.getCapability(Capabilities.EnergyStorage.ITEM) != null;
        }
        return false;
    }

    @Override
    public IItemHandlerModifiable getWrapperForDirection(Direction side) {
        return wrapperMap.computeIfAbsent(side, s -> new MultiBlockPackagerItemHandlerWrapper(this, s));
    }

    @Override
    public int get(int index) {
        if (blockEntity == null) {
            return 0;
        }
        return switch (index) {
            case 0 -> blockEntity.getEnergyStorage().getEnergyStored();
            case 1 -> blockEntity.getRemainingProgress();
            default -> 0;
        };
    }

    @Override
    public void set(int index, int value) {
        if (blockEntity == null) {
            return;
        }
        if (index == 0) {
            blockEntity.getEnergyStorage().setEnergyStored(value);
        }
        else if (index == 1) {
            blockEntity.setRemainingProgress(value);
        }
    }

    @Override
    public int getCount() {
        return 2;
    }

    @Override
    public void load(CompoundTag nbt, HolderLookup.Provider registries) {
        super.load(nbt, registries);
        if (blockEntity != null) {
            blockEntity.tryConvert();
        }
    }
}
