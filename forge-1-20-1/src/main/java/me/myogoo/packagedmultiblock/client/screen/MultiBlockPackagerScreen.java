package me.myogoo.packagedmultiblock.client.screen;

import me.myogoo.packagedmultiblock.menu.MultiBlockPackagerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import thelm.packagedauto.client.screen.BaseScreen;

public class MultiBlockPackagerScreen extends BaseScreen<MultiBlockPackagerMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.parse("packagedauto:textures/gui/packager.png");

    public MultiBlockPackagerScreen(MultiBlockPackagerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected ResourceLocation getBackgroundTexture() {
        return BACKGROUND;
    }

    @Override
    protected void renderBgAdditional(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos + 102, topPos + 53, 176, 0, menu.blockEntity.getScaledProgress(22), 16);
        int scaledEnergy = menu.blockEntity.getScaledEnergy(40);
        graphics.blit(BACKGROUND, leftPos + 10, topPos + 10 + 40 - scaledEnergy, 176, 16 + 40 - scaledEnergy, 12, scaledEnergy);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        String title = menu.blockEntity.getDisplayName().getString();
        graphics.drawString(font, title, imageWidth / 2 - font.width(title) / 2, 6, 0x404040, false);
        graphics.drawString(font, menu.inventory.getDisplayName().getString(), menu.getPlayerInvX(), menu.getPlayerInvY() - 11, 0x404040, false);
        if (mouseX - leftPos >= 10 && mouseY - topPos >= 10 && mouseX - leftPos <= 21 && mouseY - topPos <= 49) {
            graphics.renderTooltip(font, Component.literal(menu.blockEntity.getEnergyStorage().getEnergyStored()
                    + " / " + menu.blockEntity.getEnergyStorage().getMaxEnergyStored() + " FE"), mouseX - leftPos, mouseY - topPos);
        }
        super.renderLabels(graphics, mouseX, mouseY);
    }
}
