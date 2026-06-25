package me.myogoo.packagedmultiblock.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.IItemDecorator;
import thelm.packagedauto.item.PackagedAutoItems;

public final class PMBPackageBadgeDecorator implements IItemDecorator {
    private static final int BADGE_BACKGROUND = 0x99000000;
    private static final float BADGE_SCALE = 0.5F;

    @Override
    public boolean render(GuiGraphics guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
        ItemStack badge = PackagedAutoItems.PACKAGE.toStack();
        int badgeX = xOffset - 1;
        int badgeY = yOffset - 1;

        guiGraphics.fill(badgeX, badgeY, badgeX + 8, badgeY + 8, BADGE_BACKGROUND);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(badgeX, badgeY, 250.0F);
        guiGraphics.pose().scale(BADGE_SCALE, BADGE_SCALE, 1.0F);
        guiGraphics.renderFakeItem(badge, 0, 0);
        guiGraphics.pose().popPose();
        return true;
    }
}
