package me.myogoo.packagedmultiblock.integration.appeng;

import me.myogoo.packagedmultiblock.blockentity.AEMultiBlockPackagerBlockEntity;
import me.myogoo.packagedmultiblock.init.PMBBlockEntities;

import appeng.api.AECapabilities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class PMBAppEngEventHandler {
    public static final PMBAppEngEventHandler INSTANCE = new PMBAppEngEventHandler();

    private PMBAppEngEventHandler() {}

    @SubscribeEvent
    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,
                PMBBlockEntities.MULTIBLOCK_PACKAGER.get(),
                (be, side) -> be instanceof AEMultiBlockPackagerBlockEntity ae ? ae : null);
    }
}
