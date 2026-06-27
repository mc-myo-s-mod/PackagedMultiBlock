package me.myogoo.packagedmultiblock.client;

import com.mojang.blaze3d.vertex.PoseStack;
import me.myogoo.packagedmultiblock.init.PMBItems;
import me.myogoo.packagedmultiblock.item.PMBPackageItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.item.PackagedAutoItems;

public final class PMBPackageItemRenderer extends BlockEntityWithoutLevelRenderer {
    public PMBPackageItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet modelSet) {
        super(dispatcher, modelSet);
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ItemStack display = PMBPackageItem.getDisplayStack(stack);
        if (display.isEmpty() || display.is(PMBItems.PACKAGE.get())) {
            display = PackagedAutoItems.PACKAGE.toStack();
        }

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getItemRenderer().renderStatic(
                display.copy(),
                displayContext,
                packedLight,
                packedOverlay,
                poseStack,
                buffer,
                minecraft.level,
                0
        );
        poseStack.popPose();
    }
}
