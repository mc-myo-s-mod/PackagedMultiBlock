package me.myogoo.packagedmultiblock.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.IItemDecorator;

public final class PMBPackageBadgeDecorator implements IItemDecorator {
    private static final int BADGE_X_OFFSET = 8;
    private static final int BADGE_Y_OFFSET = 0;
    private static final float BADGE_Z = 1.0F;

    @Override
    public boolean render(GuiGraphics guiGraphics, Font font, ItemStack stack, int xOffset, int yOffset) {
        int x = xOffset + BADGE_X_OFFSET;
        int y = yOffset + BADGE_Y_OFFSET;

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.0F, 0.0F, BADGE_Z);

        // Flat 8x8 package badge. Do not render the PackagedAuto package item itself here:
        // item-model rendering makes the badge look like a tiny 3D box on top of the icon.
        guiGraphics.fill(x, y, x + 8, y + 8, 0xFF1B1B1B);
        guiGraphics.fill(x + 1, y + 1, x + 7, y + 7, 0xFF9B6A3D);
        guiGraphics.fill(x + 3, y + 1, x + 5, y + 7, 0xFFD8C79A);
        guiGraphics.fill(x + 1, y + 3, x + 7, y + 5, 0xFFC7AD77);
        guiGraphics.fill(x + 1, y + 1, x + 7, y + 2, 0xFFC08C55);
        guiGraphics.fill(x + 1, y + 6, x + 7, y + 7, 0xFF6B452B);

        guiGraphics.pose().popPose();
        return true;
    }
}
