package com.example.mapaddon;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

public class SquareMapAddon implements ModInitializer {

    @Override
    public void onInitialize() {
        // Check for squaremap
        if (FabricLoader.getInstance().isModLoaded("squaremap")) {

            // 1. Initialize Map Layer when Server Starts
            ServerLifecycleEvents.SERVER_STARTED.register(server -> {
                System.out.println("[SquareMapAddon] Initializing Map Providers...");
                SquaremapHelper.init();
            });

            // 2. Register the Command "/addmark"
            CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
                MarkerCommand.register(dispatcher);
            });
        }
    }
}