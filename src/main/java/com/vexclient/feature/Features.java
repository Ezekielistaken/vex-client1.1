package com.vexclient.feature;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * All modules live here. Add new ones with add(...) and they automatically
 * show up in their category panel, get saved to config, and can be toggled.
 *
 * Categories with no modules yet show "Coming soon" in the menu.
 */
public final class Features {
    private static final Logger LOG = LoggerFactory.getLogger("vexclient");

    // NOTE: ALL must be declared before any feature below.
    public static final List<Feature> ALL = new ArrayList<>();

    // ---- HUD ----
    public static final Feature WATERMARK = add(new Feature("Watermark", "VEX Client logo in the corner", Category.HUD, true, false));
    public static final Feature FPS = add(new Feature("FPS Counter", "Shows your FPS under the logo", Category.HUD, true, false));
    public static final Feature COORDS = add(new Feature("Coordinates", "Shows your XYZ position", Category.HUD, false, false));
    public static final Feature MODULE_LIST = add(new Feature("Module List", "Lists enabled modules on the right", Category.HUD, true, false));

    // ---- Client ----
    public static final Feature AUTO_SPRINT = add(new Feature("Auto Sprint", "Sprint automatically while moving forward", Category.CLIENT, false, true));

    // ---- Settings ----
    public static final Feature DANCER = add(new Feature("Floss Dancer", "Your skin flossing in the menu", Category.SETTINGS, true, false));
    public static final Feature SPARKLES = add(new Feature("Menu Sparkles", "Twinkling stars behind the menu", Category.SETTINGS, true, false));

    private Features() {
    }

    private static Feature add(Feature f) {
        ALL.add(f);
        return f;
    }

    public static List<Feature> of(Category category) {
        List<Feature> out = new ArrayList<>();
        for (Feature f : ALL) {
            if (f.category == category) {
                out.add(f);
            }
        }
        return out;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("vexclient.properties");
    }

    public static void load() {
        Path p = path();
        if (!Files.exists(p)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(p)) {
            props.load(in);
        } catch (IOException e) {
            LOG.warn("Could not read VEX config", e);
            return;
        }
        for (Feature f : ALL) {
            String v = props.getProperty(f.key());
            if (v != null) {
                f.enabled = Boolean.parseBoolean(v);
                f.anim = f.enabled ? 1f : 0f;
            }
        }
    }

    public static void save() {
        Properties props = new Properties();
        for (Feature f : ALL) {
            props.setProperty(f.key(), Boolean.toString(f.enabled));
        }
        try (OutputStream out = Files.newOutputStream(path())) {
            props.store(out, "VEX Client module settings");
        } catch (IOException e) {
            LOG.warn("Could not save VEX config", e);
        }
    }
}
