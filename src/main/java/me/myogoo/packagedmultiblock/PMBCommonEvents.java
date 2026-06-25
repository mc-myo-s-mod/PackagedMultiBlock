package me.myogoo.packagedmultiblock;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

@EventBusSubscriber(modid = PackagedMultiBlock.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class PMBCommonEvents {
    private PMBCommonEvents() {}

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                PMBBlockEntities.MULTIBLOCK_PACKAGER.get(),
                MultiBlockPackagerBlockEntity::getItemHandler);
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,
                PMBBlockEntities.MULTIBLOCK_PACKAGER.get(),
                (be, side) -> be.getEnergyStorage(side));
    }
}
