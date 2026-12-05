package com.torn;

import com.google.gson.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import com.torn.modules.*;

public final class ModuleManager {
    public static final List<Module> modules = new ArrayList<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("tornmacros.json");
    private static boolean dirty;
    private static long lastSave;

    public static void init() {
        modules.add(new AnchorMacro());
        modules.add(new SafeAnchor());
        modules.add(new CrystalMacro());
        modules.add(new KeyPearl());
        modules.add(new AimAssist());
        modules.add(new TriggerBot());
        modules.add(new ShieldBonk());
        modules.add(new AutoInvTotem());
        load();
    }

    public static <T extends Module> T get(Class<T> c) {
        for (Module m : modules) if (c.isInstance(m)) return c.cast(m);
        return null;
    }

    public static void markDirty() { dirty = true; }

    /** Called every tick: saves at most once per second when something changed. */
    public static void autosave() {
        if (dirty && System.currentTimeMillis() - lastSave > 1000) save();
    }

    public static void onFrame(float dt) {
        for (Module m : modules) {
            if (!m.enabled) continue;
            try { m.onFrame(dt); } catch (Throwable t) { TornMacros.LOG.error("onFrame " + m.name, t); }
        }
    }

    public static void save() {
        try {
            JsonObject root = new JsonObject();
            JsonObject th = new JsonObject();
            th.add("accent", Theme.preset.save());
            th.add("hue", Theme.hue.save());
            root.add("theme", th);
            JsonObject mods = new JsonObject();
            for (Module m : modules) {
                JsonObject o = new JsonObject();
                o.addProperty("enabled", m.enabled);
                o.addProperty("key", m.key);
                JsonObject s = new JsonObject();
                for (Setting st : m.settings) s.add(st.name, st.save());
                o.add("settings", s);
                mods.add(m.name, o);
            }
            root.add("modules", mods);
            Files.writeString(FILE, new GsonBuilder().setPrettyPrinting().create().toJson(root));
            dirty = false;
            lastSave = System.currentTimeMillis();
        } catch (Throwable t) {
            TornMacros.LOG.error("Failed to save config", t);
        }
    }

    public static void load() {
        try {
            if (!Files.exists(FILE)) return;
            JsonObject root = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            if (root.has("theme")) {
                JsonObject th = root.getAsJsonObject("theme");
                try { Theme.preset.load(th.get("accent")); } catch (Throwable ignored) {}
                try { Theme.hue.load(th.get("hue")); } catch (Throwable ignored) {}
            }
            JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
            for (Module m : modules) {
                if (!mods.has(m.name)) continue;
                JsonObject o = mods.getAsJsonObject(m.name);
                try { m.enabled = o.get("enabled").getAsBoolean(); } catch (Throwable ignored) {}
                try { m.key = o.get("key").getAsInt(); } catch (Throwable ignored) {}
                if (o.has("settings")) {
                    JsonObject s = o.getAsJsonObject("settings");
                    for (Setting st : m.settings) {
                        if (!s.has(st.name)) continue;
                        try { st.load(s.get(st.name)); } catch (Throwable ignored) {}
                    }
                }
            }
        } catch (Throwable t) {
            TornMacros.LOG.error("Failed to load config", t);
        }
        dirty = false;
    }

    private ModuleManager() {}
}
