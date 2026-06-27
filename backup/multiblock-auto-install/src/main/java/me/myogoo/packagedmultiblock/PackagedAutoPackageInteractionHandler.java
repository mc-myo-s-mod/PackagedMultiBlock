package me.myogoo.packagedmultiblock;

import blusunrize.immersiveengineering.api.multiblocks.MultiblockHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.component.PackagedAutoDataComponents;
import thelm.packagedauto.util.MiscHelper;

import java.util.List;
import java.util.Optional;

/**
 * Opens Packaged MultiBlock packages. PackagedAuto packages are converted by the
 * MultiBlock Packager block entity and screen.
 */
public final class PackagedAutoPackageInteractionHandler {
    private PackagedAutoPackageInteractionHandler() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PackagedAutoPackageInteractionHandler::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(PackagedAutoPackageInteractionHandler::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(PackagedAutoPackageInteractionHandler::onPlayerLoggedOut);
    }

    private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        PMBPlacementRotation.clearServer(event.getEntity());
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }

        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        if (player.isShiftKeyDown()) {
            return;
        }
        BlockPos clickedPos = event.getPos();

        IPackageRecipeInfo recipe = getPmbRecipe(stack).orElse(null);
        if (recipe == null || event.getFace() == null) {
            return;
        }

        InteractionResult result = openPmbPackage(serverLevel, player, stack, clickedPos.relative(event.getFace()), recipe,
                PMBPlacementRotation.getServerQuarterTurns(player));
        event.setCancellationResult(result);
        event.setCanceled(result != InteractionResult.PASS);
    }

    private static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        IPackageRecipeInfo recipe = getPmbRecipe(stack).orElse(null);
        if (recipe == null) {
            return;
        }

        Player player = event.getEntity();
        if (player.isShiftKeyDown()) {
            return;
        }
        BlockPos origin = player.blockPosition().relative(player.getDirection(), 2);
        InteractionResult result = openPmbPackage(serverLevel, player, stack, origin, recipe,
                PMBPlacementRotation.getServerQuarterTurns(player));
        event.setCancellationResult(result);
        event.setCanceled(result != InteractionResult.PASS);
    }

    private static Optional<IPackageRecipeInfo> getPmbRecipe(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(PMBItems.PACKAGE.get()) || !MiscHelper.INSTANCE.isPackage(stack)) {
            return Optional.empty();
        }
        return getMultiblockRecipe(stack);
    }

    private static Optional<IPackageRecipeInfo> getMultiblockRecipe(ItemStack stack) {
        IPackageRecipeInfo recipe = stack.get(PackagedAutoDataComponents.RECIPE);
        if (recipe == null || !MultiBlockPackageRecipeType.NAME.equals(recipe.getRecipeType().getName())) {
            return Optional.empty();
        }
        return Optional.of(recipe);
    }

    private static InteractionResult openPmbPackage(ServerLevel level, Player player, ItemStack packageStack, BlockPos origin,
                                                    IPackageRecipeInfo recipe, int quarterTurns) {
        ResourceLocation multiblockId = packageStack.get(PMBDataComponents.MULTIBLOCK_ID.get());
        if (multiblockId != null && player instanceof ServerPlayer serverPlayer
                && ModularMachineryHelper.placeMachine(multiblockId, level, serverPlayer, origin)) {
            consumeOne(player, packageStack);
            player.displayClientMessage(Component.translatable(
                    "message.packagedmultiblock.placed", multiblockId.toString()), true);
            return InteractionResult.CONSUME;
        }

        MultiblockHandler.IMultiblock multiblock = getPmbMultiblock(level, packageStack, recipe).orElse(null);
        if (multiblock != null) {
            Optional<BlockPos> blocked = findBlockedPosition(level, multiblock, origin, quarterTurns);
            if (blocked.isPresent()) {
                BlockPos pos = blocked.get();
                player.displayClientMessage(Component.translatable(
                        "message.packagedmultiblock.blocked", pos.getX(), pos.getY(), pos.getZ()), true);
                return InteractionResult.FAIL;
            }

            placeStructure(level, multiblock, origin, quarterTurns);
            consumeOne(player, packageStack);
            player.displayClientMessage(Component.translatable(
                    "message.packagedmultiblock.placed", multiblock.getUniqueName().toString()), true);
            return InteractionResult.CONSUME;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            ResourceLocation matchingMachine = multiblockId != null ? multiblockId : ModularMachineryHelper.findMatchingMachine(recipe.getInputs()).orElse(null);
            if (matchingMachine != null && ModularMachineryHelper.placeMachine(matchingMachine, level, serverPlayer, origin)) {
                consumeOne(player, packageStack);
                player.displayClientMessage(Component.translatable(
                        "message.packagedmultiblock.placed", matchingMachine.toString()), true);
                return InteractionResult.CONSUME;
            }
        }

        return InteractionResult.PASS;
    }

    private static Optional<MultiblockHandler.IMultiblock> getPmbMultiblock(Level level, ItemStack packageStack, IPackageRecipeInfo recipe) {
        ResourceLocation multiblockId = packageStack.get(PMBDataComponents.MULTIBLOCK_ID.get());
        if (multiblockId != null) {
            Optional<MultiblockHandler.IMultiblock> multiblock = IERecipeHelper.findMultiblock(multiblockId);
            if (multiblock.isPresent()) {
                return multiblock;
            }
        }
        return IERecipeHelper.findMatchingMultiblock(level, recipe.getInputs());
    }

    private static Optional<BlockPos> findBlockedPosition(Level level, MultiblockHandler.IMultiblock multiblock, BlockPos origin, int quarterTurns) {
        List<StructureTemplate.StructureBlockInfo> structure = multiblock.getStructure(level);
        for (StructureTemplate.StructureBlockInfo info : structure) {
            BlockState state = info.state();
            if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) {
                continue;
            }
            BlockPos placePos = origin.offset(PMBPlacementRotation.rotatePos(info.pos(), quarterTurns));
            BlockState existing = level.getBlockState(placePos);
            if (!existing.canBeReplaced()) {
                return Optional.of(placePos);
            }
        }
        return Optional.empty();
    }

    private static void placeStructure(ServerLevel level, MultiblockHandler.IMultiblock multiblock, BlockPos origin, int quarterTurns) {
        for (StructureTemplate.StructureBlockInfo info : multiblock.getStructure(level)) {
            BlockState state = info.state();
            if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) {
                continue;
            }
            level.setBlockAndUpdate(
                    origin.offset(PMBPlacementRotation.rotatePos(info.pos(), quarterTurns)),
                    PMBPlacementRotation.rotateState(state, quarterTurns));
        }
    }

    private static void consumeOne(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
    }
}
