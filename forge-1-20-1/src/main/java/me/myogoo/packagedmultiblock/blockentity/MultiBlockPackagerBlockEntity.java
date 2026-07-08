package me.myogoo.packagedmultiblock.blockentity;

import me.myogoo.packagedmultiblock.client.PMBTranslationKey;
import me.myogoo.packagedmultiblock.init.PMBBlockEntities;
import me.myogoo.packagedmultiblock.integration.modularmachinery.ModularMachineryHelper;
import me.myogoo.packagedmultiblock.item.PMBPackageItem;
import me.myogoo.packagedmultiblock.menu.MultiBlockPackagerMenu;
import me.myogoo.packagedmultiblock.recipe.MultiBlockPackageRecipeType;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandler;
import thelm.packagedauto.api.IPackageItem;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.api.IPackageRecipeList;
import thelm.packagedauto.api.IPackageRecipeListItem;
import thelm.packagedauto.block.entity.BaseBlockEntity;
import thelm.packagedauto.block.entity.PackagerBlockEntity;
import thelm.packagedauto.block.entity.PackagerExtensionBlockEntity;
import thelm.packagedauto.energy.EnergyStorage;
import thelm.packagedauto.integration.appeng.blockentity.AEPackagerBlockEntity;
import thelm.packagedauto.integration.appeng.blockentity.AEPackagerExtensionBlockEntity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class MultiBlockPackagerBlockEntity extends BaseBlockEntity {
    public static final int INPUT_START = 0;
    public static final int INPUT_COUNT = 9;
    public static final int OUTPUT_SLOT = 9;
    public static final int HOLDER_SLOT = 10;
    public static final int CHARGE_SLOT = 11;

    public static int energyCapacity = PackagerBlockEntity.energyCapacity;
    public static int energyReq = PackagerBlockEntity.energyReq;
    public static int energyUsage = PackagerBlockEntity.energyUsage;

    private boolean converting;
    private boolean receivingNetworkPackages;
    private int remainingProgress;
    private IPackageRecipeInfo networkRecipe;
    private ItemStack networkResult = ItemStack.EMPTY;

    public MultiBlockPackagerBlockEntity(BlockPos pos, BlockState state) {
        super(PMBBlockEntities.MULTIBLOCK_PACKAGER.get(), pos, state);
        setItemHandler(new MultiBlockPackagerItemHandler(this));
        setEnergyStorage(new EnergyStorage(this, energyCapacity));
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(PMBTranslationKey.Block.MULTIBLOCK_PACKAGER.key());
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MultiBlockPackagerMenu(id, inventory, this);
    }

    @Override
    public void tick() {
        if (level != null && !level.isClientSide) {
            chargeFromAdjacentPackagers();
            chargeEnergy();
            pullFromAdjacentPackagers();
            tryConvert();
            energyStorage.updateIfChanged();
        }
    }

    public void tryConvert() {
        if (converting || receivingNetworkPackages || level == null || level.isClientSide) {
            return;
        }

        RecipeSelection selection = getRecipeSelection().orElse(null);
        if (selection == null) {
            remainingProgress = 0;
            return;
        }

        ItemStack result = networkResult.isEmpty()
                ? PMBPackageItem.makePackage(selection.recipe(), 0, selection.multiblockId())
                : networkResult.copy();
        ItemStack output = itemHandler.getStackInSlot(OUTPUT_SLOT);
        if (!canOutput(result, output)) {
            return;
        }

        if (remainingProgress <= 0) {
            remainingProgress = energyReq;
        }
        int energyToUse = Math.min(energyUsage, remainingProgress);
        if (energyToUse > 0) {
            int used = energyStorage.extractEnergy(energyToUse, false);
            if (used <= 0) {
                return;
            }
            remainingProgress -= used;
            setChanged();
        }
        if (remainingProgress > 0) {
            return;
        }

        converting = true;
        try {
            if (output.isEmpty()) {
                itemHandler.setStackInSlot(OUTPUT_SLOT, result);
            }
            else {
                output.grow(1);
                itemHandler.setStackInSlot(OUTPUT_SLOT, output);
            }
            for (int slot : selection.inputSlots()) {
                ItemStack packageStack = itemHandler.getStackInSlot(slot);
                packageStack.shrink(1);
                itemHandler.setStackInSlot(slot, packageStack.isEmpty() ? ItemStack.EMPTY : packageStack);
            }
            networkRecipe = null;
            networkResult = ItemStack.EMPTY;
            setChanged();
        }
        finally {
            converting = false;
        }
    }

    private static boolean canOutput(ItemStack result, ItemStack output) {
        if (output.isEmpty()) {
            return true;
        }
        return ItemStack.isSameItemSameTags(output, result) && output.getCount() < output.getMaxStackSize();
    }

    protected void chargeEnergy() {
        ItemStack stack = itemHandler.getStackInSlot(CHARGE_SLOT);
        IEnergyStorage source = stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        if (source == null) {
            return;
        }

        int request = Math.min(
                energyStorage.getMaxReceive(),
                energyStorage.getMaxEnergyStored() - energyStorage.getEnergyStored());
        if (request <= 0) {
            return;
        }

        int extracted = source.extractEnergy(request, false);
        int received = energyStorage.receiveEnergy(extracted, false);
        if (received > 0) {
            setChanged();
        }
        if (stack.getCount() <= 0) {
            itemHandler.setStackInSlot(CHARGE_SLOT, ItemStack.EMPTY);
        }
    }

    private void chargeFromAdjacentPackagers() {
        if (level == null) {
            return;
        }
        int request = Math.min(
                energyStorage.getMaxReceive(),
                energyStorage.getMaxEnergyStored() - energyStorage.getEnergyStored());
        if (request <= 0) {
            return;
        }

        for (Direction direction : Direction.values()) {
            BlockPos neighborPos = worldPosition.relative(direction);
            BlockEntity neighbor = level.getBlockEntity(neighborPos);
            if (!(neighbor instanceof PackagerBlockEntity || neighbor instanceof PackagerExtensionBlockEntity)) {
                continue;
            }

            IEnergyStorage source = neighbor.getCapability(ForgeCapabilities.ENERGY, direction.getOpposite()).orElse(null);
            if (source == null || !source.canExtract()) {
                continue;
            }

            int extractable = source.extractEnergy(request, true);
            int receivable = energyStorage.receiveEnergy(extractable, true);
            if (receivable <= 0) {
                continue;
            }

            int extracted = source.extractEnergy(receivable, false);
            if (extracted > 0) {
                energyStorage.receiveEnergy(extracted, false);
                setChanged();
                return;
            }
        }
    }

    private void pullFromAdjacentPackagers() {
        if (level == null) {
            return;
        }

        for (Direction direction : Direction.values()) {
            BlockPos neighborPos = worldPosition.relative(direction);
            BlockEntity neighbor = level.getBlockEntity(neighborPos);
            if (isConnectedAEPackager(neighbor)
                    || !(neighbor instanceof PackagerBlockEntity || neighbor instanceof PackagerExtensionBlockEntity)) {
                continue;
            }

            IItemHandler source = neighbor.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite()).orElse(null);
            if (source == null || source.getSlots() <= OUTPUT_SLOT) {
                continue;
            }

            ItemStack simulated = source.extractItem(OUTPUT_SLOT, 1, true);
            if (simulated.isEmpty() || getValidMultiblockRecipe(simulated).isEmpty()) {
                continue;
            }

            if (!canInsertInputPackage(simulated)) {
                continue;
            }

            ItemStack extracted = source.extractItem(OUTPUT_SLOT, 1, false);
            if (!extracted.isEmpty()) {
                insertInputPackage(extracted, false);
            }
            return;
        }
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

    private boolean canInsertInputPackage(ItemStack stack) {
        return insertInputPackage(stack.copy(), true).getCount() < stack.getCount();
    }

    public ItemStack insertInputPackage(ItemStack stack, boolean simulate) {
        ItemStack remainder = stack;
        for (int slot = INPUT_START; slot < INPUT_START + INPUT_COUNT && !remainder.isEmpty(); ++slot) {
            remainder = itemHandler.insertItem(slot, remainder, simulate);
        }
        return remainder;
    }

    public void onRecipeHolderChanged() {
    }

    public boolean acceptNetworkPackages(IPackageRecipeInfo recipe, List<ItemStack> packageStacks, ItemStack resultStack) {
        if (!isMultiblockRecipe(recipe) || packageStacks.isEmpty() || !canAcceptAll(packageStacks)) {
            return false;
        }
        networkRecipe = recipe;
        networkResult = resultStack.copy();
        networkResult.setCount(1);
        receivingNetworkPackages = true;
        try {
            for (ItemStack stack : packageStacks) {
                ItemStack remainder = insertInputPackage(stack.copy(), false);
                if (!remainder.isEmpty()) {
                    return false;
                }
            }
        }
        finally {
            receivingNetworkPackages = false;
        }
        remainingProgress = energyReq;
        setChanged();
        return true;
    }

    private boolean canAcceptAll(List<ItemStack> packageStacks) {
        List<ItemStack> slots = new ArrayList<>(INPUT_COUNT);
        for (int slot = INPUT_START; slot < INPUT_START + INPUT_COUNT; ++slot) {
            slots.add(itemHandler.getStackInSlot(slot).copy());
        }
        for (ItemStack stack : packageStacks) {
            if (!insertIntoSimulatedSlots(slots, stack.copy()).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private ItemStack insertIntoSimulatedSlots(List<ItemStack> slots, ItemStack stack) {
        for (int index = 0; index < slots.size() && !stack.isEmpty(); ++index) {
            ItemStack slotStack = slots.get(index);
            int slotLimit = Math.min(stack.getMaxStackSize(), itemHandler.getSlotLimit(INPUT_START + index));
            if (slotStack.isEmpty()) {
                int moved = Math.min(stack.getCount(), slotLimit);
                ItemStack movedStack = stack.copy();
                movedStack.setCount(moved);
                slots.set(index, movedStack);
                stack.shrink(moved);
            }
            else if (ItemStack.isSameItemSameTags(slotStack, stack) && slotStack.getCount() < slotLimit) {
                int moved = Math.min(stack.getCount(), slotLimit - slotStack.getCount());
                slotStack.grow(moved);
                stack.shrink(moved);
            }
        }
        return stack;
    }

    private Optional<RecipeSelection> getRecipeSelection() {
        for (IPackageRecipeInfo holderRecipe : getAvailableHolderRecipes()) {
            if (!isMultiblockRecipe(holderRecipe)) {
                continue;
            }
            Optional<ResourceLocation> multiblockId = resolveMultiblockId(level, holderRecipe);
            Optional<int[]> inputSlots = findInputSlots(holderRecipe);
            if (inputSlots.isPresent()) {
                return Optional.of(new RecipeSelection(holderRecipe, inputSlots.get(), multiblockId.orElse(null)));
            }
        }
        return Optional.empty();
    }

    private Optional<int[]> findInputSlots(IPackageRecipeInfo recipe) {
        int requiredPackages = recipe.getPatterns().size();
        if (requiredPackages <= 0 || requiredPackages > INPUT_COUNT) {
            return Optional.empty();
        }

        int[] slots = new int[requiredPackages];
        Arrays.fill(slots, -1);
        boolean[] used = new boolean[INPUT_COUNT];
        for (int packageIndex = 0; packageIndex < requiredPackages; ++packageIndex) {
            for (int slot = INPUT_START; slot < INPUT_START + INPUT_COUNT; ++slot) {
                int usedIndex = slot - INPUT_START;
                if (used[usedIndex]) {
                    continue;
                }
                ItemStack stack = itemHandler.getStackInSlot(slot);
                IPackageRecipeInfo inputRecipe = getValidMultiblockRecipe(stack).orElse(null);
                int inputIndex = getPackageIndex(stack);
                if (inputRecipe != null && inputRecipe.equals(recipe) && inputIndex == packageIndex) {
                    slots[packageIndex] = slot;
                    used[usedIndex] = true;
                    break;
                }
            }
            if (slots[packageIndex] == -1) {
                return Optional.empty();
            }
        }
        return Optional.of(slots);
    }

    protected List<IPackageRecipeInfo> getAvailableHolderRecipes() {
        List<IPackageRecipeInfo> recipes = new ArrayList<>();
        if (isMultiblockRecipe(networkRecipe)) {
            recipes.add(networkRecipe);
        }

        ItemStack ownHolder = itemHandler.getStackInSlot(HOLDER_SLOT);
        List<IPackageRecipeInfo> ownRecipes = getHolderRecipes(ownHolder);
        if (!ownRecipes.isEmpty()) {
            recipes.addAll(ownRecipes);
            return recipes;
        }
        if (level == null) {
            return recipes;
        }

        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-1, -1, -1), worldPosition.offset(1, 1, 1))) {
            BlockEntity neighbor = level.getBlockEntity(pos);
            ItemStack holderStack = ItemStack.EMPTY;
            if (neighbor instanceof PackagerBlockEntity packager) {
                holderStack = packager.getItemHandler().getStackInSlot(HOLDER_SLOT);
            }
            else if (neighbor instanceof PackagerExtensionBlockEntity extension) {
                holderStack = extension.listStackItemHandler.getStackInSlot(0);
            }
            recipes.addAll(getHolderRecipes(holderStack));
        }
        return recipes;
    }

    private List<IPackageRecipeInfo> getHolderRecipes(ItemStack holderStack) {
        if (holderStack.isEmpty()) {
            return List.of();
        }
        if (holderStack.getItem() instanceof IPackageRecipeListItem listItem) {
            IPackageRecipeList list = listItem.getRecipeList(holderStack);
            if (list != null) {
                return list.getRecipeList();
            }
        }
        IPackageRecipeInfo recipe = getValidMultiblockRecipe(holderStack).orElse(null);
        return recipe == null ? List.of() : List.of(recipe);
    }

    public static Optional<ResourceLocation> resolveMultiblockId(net.minecraft.world.level.Level level, IPackageRecipeInfo recipe) {
        for (ItemStack output : recipe.getOutputs()) {
            if (output.isEmpty()) {
                continue;
            }
            Optional<ResourceLocation> modularMachine = ModularMachineryHelper.findMachineByOutput(output);
            if (modularMachine.isPresent()) {
                return modularMachine;
            }
        }
        return ModularMachineryHelper.findMatchingMachine(recipe.getInputs());
    }

    public int getScaledEnergy(int scale) {
        if (energyStorage.getMaxEnergyStored() <= 0) {
            return 0;
        }
        return Math.min(scale * energyStorage.getEnergyStored() / energyStorage.getMaxEnergyStored(), scale);
    }

    public int getRemainingProgress() {
        return remainingProgress;
    }

    public void setRemainingProgress(int remainingProgress) {
        this.remainingProgress = remainingProgress;
    }

    public int getScaledProgress(int scale) {
        if (energyReq <= 0 || remainingProgress <= 0) {
            return 0;
        }
        return Math.min(scale * (energyReq - remainingProgress) / energyReq, scale);
    }

    public static Optional<IPackageRecipeInfo> getValidMultiblockRecipe(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IPackageItem packageItem)) {
            return Optional.empty();
        }
        IPackageRecipeInfo recipe = packageItem.getRecipeInfo(stack);
        return isMultiblockRecipe(recipe) ? Optional.of(recipe) : Optional.empty();
    }

    private static int getPackageIndex(ItemStack stack) {
        return stack.getItem() instanceof IPackageItem packageItem ? packageItem.getIndex(stack) : -1;
    }

    public static boolean isValidRecipeHolder(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof IPackageRecipeListItem listItem) {
            IPackageRecipeList list = listItem.getRecipeList(stack);
            return list != null && list.getRecipeList().stream().anyMatch(MultiBlockPackagerBlockEntity::isMultiblockRecipe);
        }
        return getValidMultiblockRecipe(stack).isPresent();
    }

    protected static boolean isMultiblockRecipe(IPackageRecipeInfo recipe) {
        return recipe != null && MultiBlockPackageRecipeType.NAME.equals(recipe.getRecipeType().getName());
    }

    private record RecipeSelection(IPackageRecipeInfo recipe, int[] inputSlots, ResourceLocation multiblockId) {}
}
