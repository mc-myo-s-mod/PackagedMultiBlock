package me.myogoo.packagedmultiblock;

import com.mojang.logging.LogUtils;
import me.myogoo.packagedmultiblock.network.SetPlacementRotationPacket;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;
import thelm.packagedauto.api.PackagedAutoApi;

@Mod(PackagedMultiBlock.MODID)
public final class PackagedMultiBlock {
    public static final String MODID = "packagedmultiblock";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PackagedMultiBlock(IEventBus modBus) {
        PMBDataComponents.register(modBus);
        PMBBlocks.register(modBus);
        PMBBlockEntities.register(modBus);
        PMBItems.register(modBus);
        PMBMenus.register(modBus);
        PMBMultiblockItems.register(modBus);
        PMBCreativeTabs.register(modBus);
        if (ModList.get().isLoaded("ae2")) {
            modBus.register(PMBAppEngEventHandler.INSTANCE);
        }
        PackagedAutoPackageInteractionHandler.register();
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::registerPayloads);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(SetPlacementRotationPacket.TYPE, SetPlacementRotationPacket.STREAM_CODEC, SetPlacementRotationPacket::handle);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            boolean registered = PackagedAutoApi.instance().registerRecipeType(MultiBlockPackageRecipeType.INSTANCE);
            if (registered) {
                LOGGER.info("Registered PackagedAuto multiblock recipe type: {}", MultiBlockPackageRecipeType.NAME);
            }
            else {
                LOGGER.warn("PackagedAuto multiblock recipe type was already registered: {}", MultiBlockPackageRecipeType.NAME);
            }
        });
    }
}
