package me.myogoo.packagedmultiblock.client;

import blusunrize.immersiveengineering.api.multiblocks.MultiblockHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import me.myogoo.packagedmultiblock.IERecipeHelper;
import me.myogoo.packagedmultiblock.MultiBlockPackageRecipeType;
import me.myogoo.packagedmultiblock.PMBDataComponents;
import me.myogoo.packagedmultiblock.PMBItems;
import me.myogoo.packagedmultiblock.PMBPlacementRotation;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.NeoForgeRenderTypes;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.component.PackagedAutoDataComponents;
import thelm.packagedauto.util.MiscHelper;

import java.util.List;
import java.util.Optional;

import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class PMBMultiblockPreviewRenderer {
    private static final RenderType PREVIEW_RENDER_TYPE = NeoForgeRenderTypes.TRANSLUCENT_ON_PARTICLES_TARGET.get();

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
        renderPreview(minecraft, event.getPoseStack(), event.getCamera(), minecraft.renderBuffers().bufferSource(), level, origin,
                PMBPlacementRotation.getClientQuarterTurns(), multiblock.getStructure(level));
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

    private static void renderPreview(Minecraft minecraft, PoseStack poseStack, Camera camera, MultiBufferSource.BufferSource bufferSource,
                                      ClientLevel level, BlockPos origin, int quarterTurns,
                                      List<StructureTemplate.StructureBlockInfo> structure) {
        BlockRenderDispatcher blockRenderer = minecraft.getBlockRenderer();
        VertexConsumer lineBuffer = bufferSource.getBuffer(RenderType.lines());
        for (StructureTemplate.StructureBlockInfo info : structure) {
            BlockState originalState = info.state();
            if (originalState.isAir() || originalState.is(Blocks.STRUCTURE_VOID)) {
                continue;
            }
            BlockState state = PMBPlacementRotation.rotateState(originalState, quarterTurns);

            BlockPos placePos = origin.offset(PMBPlacementRotation.rotatePos(info.pos(), quarterTurns));
            BlockState existing = level.getBlockState(placePos);
            boolean blocked = !existing.canBeReplaced();
            float modelRed = blocked ? 1.0F : 1.0F;
            float modelGreen = blocked ? 0.18F : 1.0F;
            float modelBlue = blocked ? 0.12F : 1.0F;
            float overlayRed = blocked ? 1.0F : 0.35F;
            float overlayGreen = blocked ? 0.18F : 0.85F;
            float overlayBlue = blocked ? 0.12F : 1.0F;
            float modelAlpha = blocked ? 0.42F : 0.34F;
            float fillAlpha = blocked ? 0.24F : 0.10F;

            poseStack.pushPose();
            poseStack.translate(
                    placePos.getX() - camera.getPosition().x,
                    placePos.getY() - camera.getPosition().y,
                    placePos.getZ() - camera.getPosition().z);
            blockRenderer.renderSingleBlock(
                    state,
                    poseStack,
                    new PreviewBufferSource(bufferSource, PREVIEW_RENDER_TYPE, modelRed, modelGreen, modelBlue, modelAlpha),
                    LevelRenderer.getLightColor(level, placePos),
                    OverlayTexture.NO_OVERLAY,
                    net.neoforged.neoforge.client.model.data.ModelData.EMPTY,
                    PREVIEW_RENDER_TYPE);
            poseStack.popPose();

            AABB box = new AABB(placePos)
                    .move(-camera.getPosition().x, -camera.getPosition().y, -camera.getPosition().z)
                    .inflate(0.002D);
            DebugRenderer.renderFilledBox(poseStack, bufferSource, box, overlayRed, overlayGreen, overlayBlue, fillAlpha);
            LevelRenderer.renderLineBox(poseStack, lineBuffer, box, overlayRed, overlayGreen, overlayBlue, blocked ? 1.0F : 0.75F);
        }
        bufferSource.endBatch(PREVIEW_RENDER_TYPE);
        bufferSource.endBatch(RenderType.debugFilledBox());
        bufferSource.endBatch(RenderType.lines());
    }

    private record PreviewBufferSource(MultiBufferSource parent, RenderType previewRenderType, float red, float green, float blue, float alpha) implements MultiBufferSource {
        @Override
        public VertexConsumer getBuffer(RenderType renderType) {
            return new PreviewVertexConsumer(parent.getBuffer(previewRenderType), red, green, blue, alpha);
        }
    }

    private record PreviewVertexConsumer(VertexConsumer delegate, float red, float green, float blue, float alpha) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return delegate.addVertex(x, y, z);
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return delegate.setColor(scaleColor(red, this.red), scaleColor(green, this.green), scaleColor(blue, this.blue), scaleColor(alpha, this.alpha));
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return delegate.setUv(u, v);
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return delegate.setUv1(u, v);
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return delegate.setUv2(u, v);
        }

        @Override
        public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
            return delegate.setNormal(normalX, normalY, normalZ);
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int packedOverlay,
                              int packedLight, float normalX, float normalY, float normalZ) {
            VertexConsumer.super.addVertex(x, y, z, color, u, v, packedOverlay, packedLight, normalX, normalY, normalZ);
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, BakedQuad quad, float[] brightness, float red, float green, float blue,
                                float alpha, int[] lightmap, int packedOverlay, boolean readAlpha) {
            delegate.putBulkData(pose, quad, brightness, red * this.red, green * this.green, blue * this.blue,
                    alpha * this.alpha, lightmap, packedOverlay, readAlpha);
        }

        @Override
        public VertexConsumer addVertex(Vector3f pos) {
            return VertexConsumer.super.addVertex(pos);
        }

        @Override
        public VertexConsumer addVertex(PoseStack.Pose pose, Vector3f pos) {
            return VertexConsumer.super.addVertex(pose, pos);
        }

        @Override
        public VertexConsumer addVertex(PoseStack.Pose pose, float x, float y, float z) {
            return VertexConsumer.super.addVertex(pose, x, y, z);
        }

        @Override
        public VertexConsumer addVertex(Matrix4f pose, float x, float y, float z) {
            return VertexConsumer.super.addVertex(pose, x, y, z);
        }

        @Override
        public VertexConsumer setNormal(PoseStack.Pose pose, float normalX, float normalY, float normalZ) {
            return VertexConsumer.super.setNormal(pose, normalX, normalY, normalZ);
        }

        private static int scaleColor(int value, float scale) {
            return Math.clamp((int)(value * scale), 0, 255);
        }
    }
}
