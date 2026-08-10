package com.example.mapaddon;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ModConfig {

    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("squaremap_addon_config.json").toFile();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // --- Config Fields ---
    public boolean allowExternalLinks = false;
    public List<String> allowedDomains = new ArrayList<>(Arrays.asList(
            "imgur.com",
            "discordapp.com",
            "githubusercontent.com",
            "wikimedia.org"
    ));

    // --- Instance ---
    private static ModConfig instance;

    public static ModConfig get() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    public static void load() {
        if (!CONFIG_FILE.exists()) {
            instance = new ModConfig();
            save(); // Create default file
            return;
        }
        try (FileReader reader = new FileReader(CONFIG_FILE)) {
            instance = GSON.fromJson(reader, ModConfig.class);
        } catch (Exception e) {
            System.err.println("[SquaremapAddon] Failed to load config, using defaults.");
            e.printStackTrace();
            instance = new ModConfig();
        }
    }

    public static void save() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(instance, writer);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
