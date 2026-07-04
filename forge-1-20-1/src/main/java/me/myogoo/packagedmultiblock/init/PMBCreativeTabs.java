package me.myogoo.packagedmultiblock.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

public final class PMBCreativeTabs {
    private static final ResourceKey<CreativeModeTab> PACKAGED_AUTO_TAB = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            new ResourceLocation("packagedauto", "tab")
    );

    public static void addToPackagedAutoTab(BuildCreativeModeTabContentsEvent event) {
        if (!PACKAGED_AUTO_TAB.equals(event.getTabKey())) {
            return;
        }
        event.accept(PMBBlocks.MULTIBLOCK_PACKAGER_ITEM.get());
        event.accept(PMBItems.PACKAGE.get());
    }

    private PMBCreativeTabs() {}
}
