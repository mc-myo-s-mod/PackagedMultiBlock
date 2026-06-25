package me.myogoo.packagedmultiblock.client;

import blusunrize.immersiveengineering.api.multiblocks.MultiblockHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.myogoo.packagedmultiblock.IERecipeHelper;
import me.myogoo.packagedmultiblock.MultiBlockPackageRecipeType;
import me.myogoo.packagedmultiblock.PMBDataComponents;
import me.myogoo.packagedmultiblock.PMBItems;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.component.PackagedAutoDataComponents;
import thelm.packagedauto.util.MiscHelper;

import java.util.List;
import java.util.Optional;

public final class PMBMultiblockPreviewRenderer {
    private static boolean registered;
    private static ItemStack cachedPackage = ItemStack.EMPTY;
    private static ResourceLocation cachedDimension;
    private static Optional<MultiblockHandler.IMultiblock> cachedMultiblock = Optional.empty();

    private PMBMultiblockPreviewRenderer() {}

    public static void register() {
        if (!registered) {
            NeoForge.EVENT_BUS.addListener(PMBMultiblockPreviewRenderer::onRenderLevelStage);
            registered = true;
        }
    }

    private static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        LocalPlayer player = minecraft.player;
        if (level == null || player == null || player.isShiftKeyDown()) {
            return;
        }

        ItemStack packageStack = getHeldPmbPackage(player);
        if (packageStack.isEmpty()) {
            return;
        }

        IPackageRecipeInfo recipe = packageStack.get(PackagedAutoDataComponents.RECIPE);
        if (recipe == null || !MultiBlockPackageRecipeType.NAME.equals(recipe.getRecipeType().getName())) {
            return;
        }

        MultiblockHandler.IMultiblock multiblock = getCachedMultiblock(level, packageStack, recipe).orElse(null);
        if (multiblock == null) {
            return;
        }

        BlockPos origin = getPreviewOrigin(minecraft, player);
        renderPreview(event.getPoseStack(), event.getCamera(), minecraft.renderBuffers().bufferSource(), level, origin, multiblock.getStructure(level));
    }

    private static ItemStack getHeldPmbPackage(LocalPlayer player) {
        ItemStack mainHand = player.getMainHandItem();
        if (isPmbPackage(mainHand)) {
            return mainHand;
        }
        ItemStack offhand = player.getOffhandItem();
        return isPmbPackage(offhand) ? offhand : ItemStack.EMPTY;
    }

    private static boolean isPmbPackage(ItemStack stack) {
        return !stack.isEmpty() && stack.is(PMBItems.PACKAGE.get()) && MiscHelper.INSTANCE.isPackage(stack);
    }

    private static Optional<MultiblockHandler.IMultiblock> getCachedMultiblock(ClientLevel level, ItemStack packageStack, IPackageRecipeInfo recipe) {
        ResourceLocation dimension = level.dimension().location();
        if (dimension.equals(cachedDimension) && ItemStack.isSameItemSameComponents(cachedPackage, packageStack)) {
            return cachedMultiblock;
        }

        cachedPackage = packageStack.copy();
        cachedPackage.setCount(1);
        cachedDimension = dimension;
        cachedMultiblock = getMultiblock(level, packageStack, recipe);
        return cachedMultiblock;
    }

    private static Optional<MultiblockHandler.IMultiblock> getMultiblock(ClientLevel level, ItemStack packageStack, IPackageRecipeInfo recipe) {
        ResourceLocation multiblockId = packageStack.get(PMBDataComponents.MULTIBLOCK_ID.get());
        if (multiblockId != null) {
            Optional<MultiblockHandler.IMultiblock> multiblock = IERecipeHelper.findMultiblock(multiblockId);
            if (multiblock.isPresent()) {
                return multiblock;
            }
        }
        return IERecipeHelper.findMatchingMultiblock(level, recipe.getInputs());
    }

    private static BlockPos getPreviewOrigin(Minecraft minecraft, LocalPlayer player) {
        HitResult hitResult = minecraft.hitResult;
        if (hitResult instanceof BlockHitResult blockHit && hitResult.getType() == HitResult.Type.BLOCK) {
            return blockHit.getBlockPos().relative(blockHit.getDirection());
        }
        return player.blockPosition().relative(player.getDirection(), 2);
    }

    private static void renderPreview(PoseStack poseStack, Camera camera, MultiBufferSource.BufferSource bufferSource,
                                      ClientLevel level, BlockPos origin, List<StructureTemplate.StructureBlockInfo> structure) {
        VertexConsumer lineBuffer = bufferSource.getBuffer(RenderType.lines());
        for (StructureTemplate.StructureBlockInfo info : structure) {
            BlockState state = info.state();
            if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) {
                continue;
            }

            BlockPos placePos = origin.offset(info.pos());
            BlockState existing = level.getBlockState(placePos);
            boolean blocked = !existing.canBeReplaced();
            float red = blocked ? 1.0F : 0.2F;
            float green = blocked ? 0.15F : 0.85F;
            float blue = blocked ? 0.1F : 1.0F;

            AABB box = new AABB(placePos)
                    .move(-camera.getPosition().x, -camera.getPosition().y, -camera.getPosition().z)
                    .inflate(0.002D);
            DebugRenderer.renderFilledBox(poseStack, bufferSource, box, red, green, blue, blocked ? 0.22F : 0.12F);
            LevelRenderer.renderLineBox(poseStack, lineBuffer, box, red, green, blue, 0.85F);
        }
        bufferSource.endBatch(RenderType.debugFilledBox());
        bufferSource.endBatch(RenderType.lines());
    }
}
