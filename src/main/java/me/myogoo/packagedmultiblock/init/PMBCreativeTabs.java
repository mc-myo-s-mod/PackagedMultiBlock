package me.myogoo.packagedmultiblock.init;

import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import thelm.packagedauto.creativetab.PackagedAutoCreativeTabs;

public final class PMBCreativeTabs {
    public static void addToPackagedAutoTab(BuildCreativeModeTabContentsEvent event) {
        if (!PackagedAutoCreativeTabs.TAB.getKey().equals(event.getTabKey())) {
            return;
        }
        event.accept(PMBBlocks.MULTIBLOCK_PACKAGER_ITEM.get());
        event.accept(PMBItems.PACKAGE.get());
    }

    private PMBCreativeTabs() {}
}
