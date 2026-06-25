package me.myogoo.packagedmultiblock.client;

import me.myogoo.packagedmultiblock.PMBItems;
import me.myogoo.packagedmultiblock.PMBMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = "packagedmultiblock", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PMBClientEvents {
    private static BlockEntityWithoutLevelRenderer packageRenderer;

    private PMBClientEvents() {}

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        PMBMultiblockPreviewRenderer.register();
        PMBKeyMappings.registerRuntimeHandlers();
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (packageRenderer == null) {
                    Minecraft minecraft = Minecraft.getInstance();
                    packageRenderer = new PMBPackageItemRenderer(
                            minecraft.getBlockEntityRenderDispatcher(),
                            minecraft.getEntityModels()
                    );
                }
                return packageRenderer;
            }
        }, PMBItems.PACKAGE.get());
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(PMBMenus.MULTIBLOCK_PACKAGER.get(), MultiBlockPackagerScreen::new);
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(PMBKeyMappings.ROTATE_PACKAGE);
    }

    @SubscribeEvent
    public static void registerItemDecorations(RegisterItemDecorationsEvent event) {
        event.register(PMBItems.PACKAGE.get(), new PMBPackageBadgeDecorator());
    }
}
