package me.myogoo.packagedmultiblock.blockentity;

import me.myogoo.packagedmultiblock.init.PMBBlocks;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.config.PowerUnit;
import appeng.api.features.IPlayerRegistry;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.storage.IStorageService;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import appeng.api.util.AECableType;
import appeng.api.util.AEColor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.component.PackagedAutoDataComponents;

public class AEMultiBlockPackagerBlockEntity extends MultiBlockPackagerBlockEntity implements IInWorldGridNodeHost, IGridNodeListener<AEMultiBlockPackagerBlockEntity>, IActionHost {
    private final IActionSource source;
    private IManagedGridNode gridNode;
    private boolean firstTick = true;

    public AEMultiBlockPackagerBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
        source = IActionSource.ofMachine(this);
    }

    @Override
    public void tick() {
        if (firstTick) {
            firstTick = false;
            getMainNode().create(level, worldPosition);
        }
        super.tick();
        if (level != null && !level.isClientSide && level.getGameTime() % 4 == 0) {
            chargeMEEnergy();
            ejectOutputToME();
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (gridNode != null) {
            gridNode.destroy();
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (gridNode != null) {
            gridNode.destroy();
        }
    }

    @Override
    public IGridNode getGridNode(Direction dir) {
        return getActionableNode();
    }

    @Override
    public AECableType getCableConnectionType(Direction dir) {
        return AECableType.SMART;
    }

    @Override
    public void onSaveChanges(AEMultiBlockPackagerBlockEntity nodeOwner, IGridNode node) {
        setChanged();
    }

    public IManagedGridNode getMainNode() {
        if (gridNode == null) {
            gridNode = GridHelper.createManagedNode(this, this);
            gridNode.setTagName("node");
            gridNode.setVisualRepresentation(PMBBlocks.MULTIBLOCK_PACKAGER.get());
            gridNode.setGridColor(AEColor.TRANSPARENT);
            gridNode.setIdlePowerUsage(1);
            gridNode.setInWorldNode(true);
            if (ownerUUID != null && level instanceof ServerLevel) {
                gridNode.setOwningPlayerId(IPlayerRegistry.getMapping(level).getPlayerId(ownerUUID));
            }
        }
        return gridNode;
    }

    @Override
    public IGridNode getActionableNode() {
        return getMainNode().getNode();
    }

    @Override
    protected void pullFromNetwork() {
        // Intentionally disabled: multiblock packages must pass through a placed MultiBlock Packager.
        // AE2 automation hands exact package inputs to this block from the PMB recipe pushPattern path.
    }

    private boolean hasInputPackage(IPackageRecipeInfo recipe, int packageIndex) {
        for (int slot = INPUT_START; slot < INPUT_START + INPUT_COUNT; ++slot) {
            ItemStack stack = itemHandler.getStackInSlot(slot);
            IPackageRecipeInfo inputRecipe = getValidMultiblockRecipe(stack).orElse(null);
            Integer inputIndex = stack.get(PackagedAutoDataComponents.PACKAGE_INDEX);
            if (inputRecipe != null && inputRecipe.equals(recipe) && inputIndex != null && inputIndex == packageIndex) {
                return true;
            }
        }
        return false;
    }

    private int getInsertSlot(ItemStack stack) {
        for (int slot = INPUT_START; slot < INPUT_START + INPUT_COUNT; ++slot) {
            if (itemHandler.insertItem(slot, stack.copy(), true).getCount() < stack.getCount()) {
                return slot;
            }
        }
        return -1;
    }

    private void chargeMEEnergy() {
        if (!getMainNode().isActive()) {
            return;
        }
        IGrid grid = getMainNode().getGrid();
        IEnergyService energyService = grid.getEnergyService();
        double conversion = PowerUnit.FE.convertTo(PowerUnit.AE, 1);
        int request = Math.min(energyStorage.getMaxReceive(), energyStorage.getMaxEnergyStored() - energyStorage.getEnergyStored());
        if (request <= 0) {
            return;
        }
        double available = energyService.extractAEPower((request + 0.5) * conversion, Actionable.SIMULATE, PowerMultiplier.CONFIG);
        int extract = (int)(available / conversion);
        if (extract <= 0) {
            return;
        }
        energyService.extractAEPower(extract * conversion, Actionable.MODULATE, PowerMultiplier.CONFIG);
        energyStorage.receiveEnergy(extract, false);
    }

    private void ejectOutputToME() {
        if (!getMainNode().isActive()) {
            return;
        }
        ItemStack output = itemHandler.getStackInSlot(OUTPUT_SLOT);
        if (output.isEmpty()) {
            return;
        }
        IGrid grid = getMainNode().getGrid();
        IStorageService storageService = grid.getStorageService();
        MEStorage inventory = storageService.getInventory();
        AEItemKey key = AEItemKey.of(output);
        int count = output.getCount();

        // Do not use StorageHelper.poweredInsert here. AE2 standalone crafting jobs can report 0 accepted
        // during SIMULATE even when a direct MODULATE insert would update the CPU's waitingFor bookkeeping.
        // AE2's own pattern-provider return inventory also inserts returned stacks directly into ME storage.
        int inserted = (int) inventory.insert(key, count, Actionable.MODULATE, source);
        if (inserted == count) {
            itemHandler.setStackInSlot(OUTPUT_SLOT, ItemStack.EMPTY);
        }
        else if (inserted > 0) {
            itemHandler.setStackInSlot(OUTPUT_SLOT, key.toStack(count - inserted));
        }
    }

    @Override
    public void loadAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.loadAdditional(nbt, registries);
        if (nbt.contains("node")) {
            getMainNode().loadFromNBT(nbt);
        }
    }

    @Override
    public void saveAdditional(CompoundTag nbt, HolderLookup.Provider registries) {
        super.saveAdditional(nbt, registries);
        if (gridNode != null) {
            gridNode.saveToNBT(nbt);
        }
    }
}
