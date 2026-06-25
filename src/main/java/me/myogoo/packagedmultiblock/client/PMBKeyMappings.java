package me.myogoo.packagedmultiblock.client;

import com.mojang.blaze3d.platform.InputConstants;
import me.myogoo.packagedmultiblock.MultiBlockPackageRecipeType;
import me.myogoo.packagedmultiblock.PMBItems;
import me.myogoo.packagedmultiblock.PMBPlacementRotation;
import me.myogoo.packagedmultiblock.network.SetPlacementRotationPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.component.PackagedAutoDataComponents;
import thelm.packagedauto.util.MiscHelper;

public final class PMBKeyMappings {
    public static final KeyMapping ROTATE_PACKAGE = new KeyMapping(
            "key.packagedmultiblock.rotate_package",
            KeyConflictContext.IN_GAME,
            KeyModifier.NONE,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.categories.packagedmultiblock");

    private static boolean runtimeHandlersRegistered;
    private static boolean hadPlayer;

    private PMBKeyMappings() {}

    public static void registerRuntimeHandlers() {
        if (!runtimeHandlersRegistered) {
            NeoForge.EVENT_BUS.addListener(PMBKeyMappings::onClientTick);
            runtimeHandlersRegistered = true;
        }
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            if (hadPlayer) {
                PMBPlacementRotation.resetClient();
                hadPlayer = false;
            }
            clearPendingClicks();
            return;
        }
        hadPlayer = true;
        if (minecraft.screen != null) {
            clearPendingClicks();
            return;
        }

        while (ROTATE_PACKAGE.consumeClick()) {
            if (!ROTATE_PACKAGE.isConflictContextAndModifierActive() || !isHoldingPmbPackage(player)) {
                continue;
            }

            int quarterTurns = PMBPlacementRotation.cycleClientClockwise();
            PacketDistributor.sendToServer(new SetPlacementRotationPacket(quarterTurns));
            player.displayClientMessage(Component.translatable(
                    "message.packagedmultiblock.rotation",
                    PMBPlacementRotation.degreesText(quarterTurns)), true);
        }
    }

    private static boolean isHoldingPmbPackage(LocalPlayer player) {
        return isPmbPackage(player.getMainHandItem()) || isPmbPackage(player.getOffhandItem());
    }

    private static void clearPendingClicks() {
        while (ROTATE_PACKAGE.consumeClick()) {
            // discard buffered clicks outside normal in-world package use
        }
    }

    private static boolean isPmbPackage(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(PMBItems.PACKAGE.get()) || !MiscHelper.INSTANCE.isPackage(stack)) {
            return false;
        }
        IPackageRecipeInfo recipe = stack.get(PackagedAutoDataComponents.RECIPE);
        return recipe != null && MultiBlockPackageRecipeType.NAME.equals(recipe.getRecipeType().getName());
    }
}
