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
import thelm.packagedauto.integration.appeng.blockentity.AEPackagerBlockEntity;
import thelm.packagedauto.integration.appeng.blockentity.AEPackagerExtensionBlockEntity;

import java.util.List;

public final class PMBPackageTransferHelper {
    private PMBPackageTransferHelper() {}

    public static boolean moveOutputToAdjacentMultiBlockPackager(Level level, BlockPos sourcePos, IItemHandlerModifiable source, int outputSlot) {
        if (level == null || sourcePos == null || source == null || outputSlot >= source.getSlots()) {
            return false;
        }
        if (isConnectedAEPackager(level.getBlockEntity(sourcePos))) {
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

    private static boolean isConnectedAEPackager(BlockEntity blockEntity) {
        if (blockEntity instanceof AEPackagerBlockEntity packager) {
            return packager.getMainNode().isActive();
        }
        if (blockEntity instanceof AEPackagerExtensionBlockEntity extension) {
            return extension.getMainNode().isActive();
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
}
