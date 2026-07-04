package me.myogoo.packagedmultiblock.menu;

import me.myogoo.packagedmultiblock.blockentity.MultiBlockPackagerBlockEntity;
import me.myogoo.packagedmultiblock.init.PMBMenus;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import thelm.packagedauto.menu.BaseMenu;
import thelm.packagedauto.slot.RemoveOnlySlot;
import thelm.packagedauto.slot.SingleStackSlot;

public class MultiBlockPackagerMenu extends BaseMenu<MultiBlockPackagerBlockEntity> {
    public MultiBlockPackagerMenu(int windowId, Inventory inventory, MultiBlockPackagerBlockEntity blockEntity) {
        super(PMBMenus.MULTIBLOCK_PACKAGER.get(), windowId, inventory, blockEntity);
        for (int i = 0; i < 3; ++i)  {
            for (int j = 0; j < 3; ++j) {
                addSlot(new SlotItemHandler(itemHandler, MultiBlockPackagerBlockEntity.INPUT_START + j + i * 3, 44 + j * 18, 17 + i * 18));
            }
        }
        addSlot(new RemoveOnlySlot(itemHandler, MultiBlockPackagerBlockEntity.OUTPUT_SLOT, 134, 53));
        addSlot(new SingleStackSlot(itemHandler, MultiBlockPackagerBlockEntity.HOLDER_SLOT, 134, 17));
        addSlot(new SlotItemHandler(itemHandler, MultiBlockPackagerBlockEntity.CHARGE_SLOT, 8, 53));
        setupPlayerInventory();
    }

    @Override
    public boolean performMerge(Player player, int slotIndex, ItemStack stack) {
        int machineSlots = getSizeInventory();
        if (slotIndex < machineSlots) {
            return moveItemStackTo(stack, machineSlots, slots.size(), true);
        }
        if (itemHandler.isItemValid(MultiBlockPackagerBlockEntity.CHARGE_SLOT, stack)) {
            return moveItemStackTo(stack, MultiBlockPackagerBlockEntity.CHARGE_SLOT, MultiBlockPackagerBlockEntity.CHARGE_SLOT + 1, false);
        }
        if (itemHandler.isItemValid(MultiBlockPackagerBlockEntity.HOLDER_SLOT, stack)) {
            return moveItemStackTo(stack, MultiBlockPackagerBlockEntity.HOLDER_SLOT, MultiBlockPackagerBlockEntity.HOLDER_SLOT + 1, false);
        }
        return moveItemStackTo(stack,
                MultiBlockPackagerBlockEntity.INPUT_START,
                MultiBlockPackagerBlockEntity.INPUT_START + MultiBlockPackagerBlockEntity.INPUT_COUNT,
                false);
    }
}
