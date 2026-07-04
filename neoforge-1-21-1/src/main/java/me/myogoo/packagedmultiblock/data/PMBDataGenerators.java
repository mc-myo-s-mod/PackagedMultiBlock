package me.myogoo.packagedmultiblock.data;

import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class PMBDataGenerators {
    public static void gatherData(GatherDataEvent event) {
        event.getGenerator().addProvider(event.includeServer(), new PMBRecipeProvider(event.getGenerator().getPackOutput()));
    }

    private PMBDataGenerators() {
    }
}
