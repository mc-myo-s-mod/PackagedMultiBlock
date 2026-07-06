package me.myogoo.packagedmultiblock;

import me.myogoo.packagedmultiblock.data.PMBDataGenerators;
import me.myogoo.packagedmultiblock.init.PMBBlockEntities;
import me.myogoo.packagedmultiblock.init.PMBBlocks;
import me.myogoo.packagedmultiblock.init.PMBCreativeTabs;
import me.myogoo.packagedmultiblock.init.PMBItems;
import me.myogoo.packagedmultiblock.init.PMBMenus;
import me.myogoo.packagedmultiblock.recipe.MultiBlockPackageRecipeType;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import thelm.packagedauto.api.PackagedAutoApi;

@Mod(PackagedMultiBlock.MODID)
public final class PackagedMultiBlock {
    public static final String MODID = "packagedmultiblock";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PackagedMultiBlock() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        PMBBlocks.register(modBus);
        PMBBlockEntities.register(modBus);
        PMBItems.register(modBus);
        PMBMenus.register(modBus);
        modBus.addListener(PMBCreativeTabs::addToPackagedAutoTab);
        modBus.addListener(PMBDataGenerators::gatherData);
        modBus.addListener(this::commonSetup);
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
