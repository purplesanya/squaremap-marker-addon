package com.example.mapaddon;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

// Map imports (Explicit)
import xyz.jpenilla.squaremap.api.*;
import xyz.jpenilla.squaremap.api.marker.Marker;
import xyz.jpenilla.squaremap.api.marker.MarkerOptions;

// Image imports (Specific to avoid 'Point' collision)
import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.RenderingHints;

// Standard Java imports
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class SquaremapHelper {

    // Map<"WorldID_Category", Provider>
    private static final Map<String, SimpleLayerProvider> providers = new HashMap<>();
    private static final Map<String, Key> COLOR_KEYS = new HashMap<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File SAVE_FILE = FabricLoader.getInstance().getConfigDir().resolve("squaremap_markers.json").toFile();
    private static MarkerData currentData = new MarkerData();

    // Settings
    private static final int COLOR_ICON_SIZE = 10;
    private static final int URL_ICON_SIZE = 16;
    private static final int IMG_RESOLUTION = 16;

    public static void init() {
        // Load Config First
        ModConfig.load();

        Squaremap api = SquaremapProvider.get();

        // Register Colors
        registerColor(api, "red",        0xFFFF0000);
        registerColor(api, "green",      0xFF00FF00);
        registerColor(api, "blue",       0xFF0000FF);
        registerColor(api, "yellow",     0xFFFFFF00);
        registerColor(api, "orange",     0xFFFFA500);
        registerColor(api, "purple",     0xFF800080);
        registerColor(api, "white",      0xFFFFFFFF);
        registerColor(api, "black",      0xFF000000);
        registerColor(api, "cyan",       0xFF00FFFF);
        registerColor(api, "magenta",    0xFFFF00FF);
        registerColor(api, "pink",       0xFFFF69B4);
        registerColor(api, "brown",      0xFF8B4513);
        registerColor(api, "gray",       0xFF808080);
        registerColor(api, "light_blue", 0xFF87CEFA);

        // Load markers
        loadMarkers();
    }

    private static void registerColor(Squaremap api, String name, int color) {
        try {
            Key key = Key.of("icon_" + name);
            BufferedImage image = new BufferedImage(IMG_RESOLUTION, IMG_RESOLUTION, BufferedImage.TYPE_INT_ARGB);
            for (int x = 0; x < IMG_RESOLUTION; x++) {
                for (int y = 0; y < IMG_RESOLUTION; y++) {
                    image.setRGB(x, y, color);
                }
            }
            api.iconRegistry().register(key, image);
            COLOR_KEYS.put(name, key);
        } catch (Exception e) { e.printStackTrace(); }
    }

    // --- HELPER: Get or Create Layer ---
    private static SimpleLayerProvider getProvider(String worldId, String category) {
        String mapKey = worldId + "_" + category;

        if (providers.containsKey(mapKey)) {
            return providers.get(mapKey);
        }

        String cleanId = "layer_" + category.toLowerCase().replaceAll("[^a-z0-9]", "");
        Key layerKey = Key.of(cleanId);

        SimpleLayerProvider provider = SimpleLayerProvider.builder(category)
                .showControls(true)
                .defaultHidden(false)
                .build();

        SquaremapProvider.get().mapWorlds().forEach(w -> {
            if (w.identifier().asString().equals(worldId)) {
                if (!w.layerRegistry().hasEntry(layerKey)) {
                    w.layerRegistry().register(layerKey, provider);
                }
            }
        });

        providers.put(mapKey, provider);
        return provider;
    }

    // --- CREATION LOGIC ---

    public static void createMarker(ServerWorld world, BlockPos pos, String name, String iconInput, String category, String creator) {
        String worldId = world.getRegistryKey().getValue().toString();
        String uuid = UUID.randomUUID().toString();
        String type = iconInput.startsWith("http") ? "url" : "color";

        MarkerData.SavedMarker savedMarker = new MarkerData.SavedMarker(
                uuid, worldId, pos.getX(), pos.getZ(), name, type, iconInput,
                category, creator, System.currentTimeMillis()
        );
        currentData.markers.add(savedMarker);

        saveMarkers();
        renderMarker(savedMarker);
    }

    // --- DELETE LOGIC ---

    public static boolean deleteMarker(String markerName) {
        MarkerData.SavedMarker target = null;
        for (MarkerData.SavedMarker m : currentData.markers) {
            if (m.name.equals(markerName)) {
                target = m;
                break;
            }
        }

        if (target == null) return false;

        currentData.markers.remove(target);
        saveMarkers();

        SimpleLayerProvider provider = getProvider(target.worldId, target.category);
        Key markerKey = Key.of("mark_" + target.uuid.substring(0, 8));
        if (provider.hasMarker(markerKey)) {
            provider.removeMarker(markerKey);
        }

        return true;
    }

    public static java.util.Collection<String> getMarkerNames() {
        java.util.List<String> names = new java.util.ArrayList<>();
        for (MarkerData.SavedMarker m : currentData.markers) {
            names.add(m.name);
        }
        return names;
    }

    public static MarkerData getMarkerData() {
        return currentData;
    }

    // --- RENDER LOGIC ---

    private static void renderMarker(MarkerData.SavedMarker data) {
        SimpleLayerProvider provider = getProvider(data.worldId, data.category);

        Key markerKey = Key.of("mark_" + data.uuid.substring(0, 8));
        // Explicitly use the Squaremap Point to be safe
        xyz.jpenilla.squaremap.api.Point point = xyz.jpenilla.squaremap.api.Point.of(data.x, data.z);

        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(data.timestamp));
        String html = String.format(
                "<div style='text-align:center; min-width:100px'>" +
                "  <h3 style='margin:0; color:#ffffff'>%s</h3>" +
                        "  <hr style='border: 0.5px solid #555'/>" +
                        "  <div style='font-size:0.9em'>Created by: <span style='color:gold'>%s</span></div>" +
                        "  <div style='font-size:0.8em; color:#aaa'>%s</div>" +
                        "</div>",
                escapeHtml(data.name), escapeHtml(data.creator), date
        );

        MarkerOptions options = MarkerOptions.builder().hoverTooltip(html).build();

        if (data.iconType.equals("url")) {
            Key customIconKey = Key.of("custom_" + data.uuid.hashCode());

            CompletableFuture.runAsync(() -> {
                try {
                    if (!SquaremapProvider.get().iconRegistry().hasEntry(customIconKey)) {

                        ModConfig config = ModConfig.get();
                        URI iconUri = URI.create(data.iconValue);
                        String host = iconUri.getHost();
                        if (!"https".equalsIgnoreCase(iconUri.getScheme()) || host == null) {
                            throw new Exception("Only HTTPS image URLs are supported");
                        }

                        List<String> allowedDomains = config.allowedDomains == null ? List.of() : config.allowedDomains;
                        boolean allowed = config.allowExternalLinks || allowedDomains.stream()
                                .map(String::toLowerCase)
                                .anyMatch(domain -> host.equalsIgnoreCase(domain) || host.toLowerCase().endsWith("." + domain));
                        if (!allowed) throw new Exception("Domain blocked: " + host);

                        HttpURLConnection connection = (HttpURLConnection) iconUri.toURL().openConnection();
                        connection.setRequestProperty("User-Agent", "Mozilla/5.0");
                        connection.setConnectTimeout(5000);
                        connection.setReadTimeout(5000);
                        connection.setInstanceFollowRedirects(false);
                        connection.connect();

                        if (connection.getResponseCode() / 100 != 2) throw new Exception("HTTP " + connection.getResponseCode());
                        if (connection.getContentType() == null || !connection.getContentType().toLowerCase().startsWith("image/")) {
                            throw new Exception("Remote resource is not an image");
                        }

                        try (InputStream stream = connection.getInputStream()) {
                            BufferedImage original = ImageIO.read(stream);
                            if (original == null) throw new Exception("Not an image");

                            BufferedImage resized = new BufferedImage(IMG_RESOLUTION, IMG_RESOLUTION, BufferedImage.TYPE_INT_ARGB);
                            Graphics2D g = resized.createGraphics();
                            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                            g.drawImage(original, 0, 0, IMG_RESOLUTION, IMG_RESOLUTION, null);
                            g.dispose();

                            SquaremapProvider.get().iconRegistry().register(customIconKey, resized);
                        }
                    }
                    Marker marker = Marker.icon(point, customIconKey, URL_ICON_SIZE);
                    marker.markerOptions(options);
                    provider.addMarker(markerKey, marker);

                } catch (Exception e) {
                    System.err.println("[SquaremapAddon] " + e.getMessage());
                    Marker marker = Marker.icon(point, COLOR_KEYS.get("red"), COLOR_ICON_SIZE);
                    marker.markerOptions(MarkerOptions.builder().hoverTooltip(html + "<br/><b style='color:red'>Image Failed</b>").build());
                    provider.addMarker(markerKey, marker);
                }
            });

        } else {
            Key iconKey = COLOR_KEYS.getOrDefault(data.iconValue.toLowerCase(), COLOR_KEYS.get("red"));
            Marker marker = Marker.icon(point, iconKey, COLOR_ICON_SIZE);
            marker.markerOptions(options);
            provider.addMarker(markerKey, marker);
        }
    }

    private static String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    // --- SAVE/LOAD ---

    private static void saveMarkers() {
        try (FileWriter writer = new FileWriter(SAVE_FILE)) {
            GSON.toJson(currentData, writer);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static void loadMarkers() {
        if (!SAVE_FILE.exists()) return;
        try (FileReader reader = new FileReader(SAVE_FILE)) {
            currentData = GSON.fromJson(reader, MarkerData.class);
            if (currentData == null) currentData = new MarkerData();

            for (MarkerData.SavedMarker savedMarker : currentData.markers) {
                if (savedMarker.category == null) savedMarker.category = "Default";
                if (savedMarker.creator == null) savedMarker.creator = "Server";
                renderMarker(savedMarker);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
}
