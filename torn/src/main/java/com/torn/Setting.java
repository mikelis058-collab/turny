package com.torn;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public abstract class Setting {
    public final String name;
    /** Lets a module hide settings that don't apply (e.g. per combat style). */
    public java.util.function.BooleanSupplier visible = () -> true;
    protected Setting(String name) { this.name = name; }
    public abstract JsonElement save();
    public abstract void load(JsonElement e);

    public static class Bool extends Setting {
        public boolean value;
        public Bool(String n, boolean v) { super(n); value = v; }
        public boolean get() { return value; }
        public void toggle() { value = !value; ModuleManager.markDirty(); }
        public JsonElement save() { return new JsonPrimitive(value); }
        public void load(JsonElement e) { value = e.getAsBoolean(); }
    }

    public static class Num extends Setting {
        public final double min, max, step;
        public double value;
        public Num(String n, double min, double max, double step, double v) {
            super(n); this.min = min; this.max = max; this.step = step; this.value = v;
        }
        public double get() { return value; }
        public int getInt() { return (int) Math.round(value); }
        public void set(double v) {
            v = Math.max(min, Math.min(max, v));
            v = Math.round(v / step) * step;
            if (v != value) { value = v; ModuleManager.markDirty(); }
        }
        public String text() { return step >= 1 ? String.valueOf((int) Math.round(value)) : String.format("%.1f", value); }
        public float pct() { return (float) ((value - min) / (max - min)); }
        public JsonElement save() { return new JsonPrimitive(value); }
        public void load(JsonElement e) { value = Math.max(min, Math.min(max, e.getAsDouble())); }
    }

    public static class Mode extends Setting {
        public final String[] options;
        public int index;
        public Mode(String n, String[] options, int index) { super(n); this.options = options; this.index = index; }
        public String get() { return options[index]; }
        public boolean is(String s) { return options[index].equals(s); }
        public void cycle(int dir) {
            index = (index + dir + options.length) % options.length;
            ModuleManager.markDirty();
        }
        public JsonElement save() { return new JsonPrimitive(options[index]); }
        public void load(JsonElement e) {
            String s = e.getAsString();
            for (int i = 0; i < options.length; i++) if (options[i].equals(s)) index = i;
        }
    }
}
