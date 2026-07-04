package me.myogoo.packagedmultiblock.data;

import net.minecraftforge.data.event.GatherDataEvent;

public final class PMBDataGenerators {
    public static void gatherData(GatherDataEvent event) {
        event.getGenerator().addProvider(event.includeServer(), new PMBRecipeProvider(event.getGenerator().getPackOutput()));
    }

    private PMBDataGenerators() {
    }
}
