package me.myogoo.packagedmultiblock.client;

import me.myogoo.packagedmultiblock.client.screen.MultiBlockPackagerScreen;
import me.myogoo.packagedmultiblock.init.PMBItems;
import me.myogoo.packagedmultiblock.init.PMBMenus;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "packagedmultiblock", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PMBClientEvents {
    private PMBClientEvents() {}

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(PMBMenus.MULTIBLOCK_PACKAGER.get(), MultiBlockPackagerScreen::new));
    }

    @SubscribeEvent
    public static void registerItemDecorations(RegisterItemDecorationsEvent event) {
        event.register(PMBItems.PACKAGE.get(), new PMBPackageBadgeDecorator());
    }
}
