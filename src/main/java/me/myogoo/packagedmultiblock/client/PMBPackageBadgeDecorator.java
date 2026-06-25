package me.myogoo.packagedmultiblock.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.IItemDecorator;
import thelm.packagedauto.item.PackagedAutoItems;

public final class PMBPackageBadgeDecorator implements IItemDecorator {
    private static final float BADGE_SCALE = 0.5F;
    private static final float BADGE_Z = 16.0F;

    @Override
    public boolean render(GuiGraphics guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
        ItemStack badge = PackagedAutoItems.PACKAGE.toStack();

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(xOffset + 8.0F, yOffset, BADGE_Z);
        guiGraphics.pose().scale(BADGE_SCALE, BADGE_SCALE, 1.0F);
        guiGraphics.renderFakeItem(badge, 0, 0);
        guiGraphics.pose().popPose();
        return true;
    }
}
