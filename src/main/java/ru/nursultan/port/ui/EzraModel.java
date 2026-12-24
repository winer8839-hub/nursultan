package ru.nursultan.port.ui;

import java.awt.Color;
import java.util.*;
import java.util.function.*;
import ru.nursultan.port.Modules;

/** Bridge between the ClickGUI and the client's modules. */
final class EzraModel {
    public static abstract class Setting {
        public final String name;
        private BooleanSupplier visible = () -> true;
        protected Runnable pull = () -> {};
        Setting(String name) { this.name = name == null ? "" : name; }
        public boolean isVisible() {
            try { pull.run(); return visible.getAsBoolean(); }
            catch (RuntimeException ignored) { return false; }
        }
        public void refresh() { try { pull.run(); } catch (RuntimeException ignored) {} }
        @SuppressWarnings("unchecked")
        public <T extends Setting> T showIf(BooleanSupplier condition) {
            visible = condition == null ? () -> true : condition;
            return (T) this;
        }
    }

    public static final class Section extends Setting {
        public Section(String name) { super(name); }
    }

    public static class Bool extends Setting {
        public boolean value;
        private Consumer<Boolean> push;
        public Bool(String name, boolean value) { super(name); this.value = value; this.push = v -> this.value = v; }
        public void bind(BooleanSupplier getter, Consumer<Boolean> setter) {
            this.pull = () -> this.value = getter.getAsBoolean();
            this.push = setter;
            refresh();
        }
        public void set(boolean next) {
            if (next != value) {
                value = next;
                push.accept(next);
            }
        }
        public boolean on() { return value && isVisible(); }
    }

    public static final class Slider extends Setting {
        public final float min, max, step;
        public final String suffix;
        public float value;
        private Consumer<Float> push;
        public Slider(String name, float value, float min, float max, float step, String suffix) {
            super(name);
            this.min = min; this.max = max; this.step = Math.max(0.0001f, step);
            this.suffix = suffix == null ? "" : suffix; this.value = value;
            this.push = v -> this.value = v;
        }
        public void bind(DoubleSupplier getter, DoubleConsumer setter) {
            this.pull = () -> this.value = (float) getter.getAsDouble();
            this.push = v -> setter.accept(v.doubleValue());
            refresh();
        }
        public void set(float v) {
            v = Math.round((v - min) / step) * step + min;
            v = Math.max(min, Math.min(max, v));
            if (Math.abs(v - value) > 0.00001f) { value = v; push.accept(v); }
        }
        public float frac() { return max <= min ? 0f : (value - min) / (max - min); }
        public String text() {
            String n = step >= 1f ? String.valueOf(Math.round(value))
                    : String.format(Locale.ROOT, step >= 0.1f ? "%.1f" : "%.2f", value);
            return n + suffix;
        }
    }

    public static final class Mode extends Setting {
        public String[] modes;
        public int index;
        public boolean open;
        private Supplier<String> getter;
        private Supplier<List<String>> choices;
        private Consumer<String> setter;
        public Mode(String name, int index, String... modes) {
            super(name);
            this.modes = modes == null ? new String[0] : modes.clone();
            this.index = this.modes.length == 0 ? 0 : Math.max(0, Math.min(this.modes.length - 1, index));
            this.getter = this::get;
            this.choices = () -> Arrays.asList(this.modes);
            this.setter = v -> select(v);
        }
        public void bind(Supplier<String> getter, Consumer<String> setter, Supplier<List<String>> choices) {
            this.getter = getter; this.setter = setter; this.choices = choices;
            this.pull = () -> {
                String current = getter.get();
                List<String> available = new ArrayList<>(choices.get());
                if (current != null && !available.contains(current)) available.add(0, current);
                this.modes = available.toArray(String[]::new);
                int found = -1;
                for (int i = 0; i < modes.length; i++) if (Objects.equals(modes[i], current)) { found = i; break; }
                if (found >= 0) index = found;
            };
            refresh();
        }
        public String get() { return modes.length == 0 ? "—" : modes[Math.max(0, Math.min(index, modes.length - 1))]; }
        public void select(int i) {
            if (modes.length == 0) return;
            i = Math.max(0, Math.min(modes.length - 1, i));
            if (i != index) { index = i; setter.accept(modes[i]); }
        }
        public void select(String mode) {
            for (int i = 0; i < modes.length; i++) if (modes[i].equals(mode)) { select(i); return; }
        }
        public void next() { if (modes.length > 0) select((index + 1) % modes.length); }
        public void prev() { if (modes.length > 0) select((index + modes.length - 1) % modes.length); }
    }

    public static class Group extends Setting {
        public final List<Setting> children = new ArrayList<>();
        public boolean open = true;
        public Group(String name, Setting... children) {
            super(name);
            if (children != null) this.children.addAll(Arrays.asList(children));
        }
        @Override public boolean isVisible() {
            if (!super.isVisible()) return false;
            for (Setting child : children) if (child.isVisible()) return true;
            return children.isEmpty();
        }
    }

    public static final class Multi extends Group {
        private int selectedCount;
        public Multi(String name) { super(name); }
        public void bind(List<ru.nursultan.port.Modules.Option> members) {
            this.children.clear();
            for (var member : members) {
                MultiOption option = new MultiOption(member.label());
                option.bind(member::enabled, member::setEnabled);
                this.children.add(option);
            }
            this.pull = () -> {
                int count = 0;
                for (Setting child : children) {
                    child.refresh();
                    if (child instanceof Bool b && b.value) count++;
                }
                selectedCount = count;
            };
            refresh();
        }
        public int selectedCount() { refresh(); return selectedCount; }
    }

    public static final class MultiOption extends Bool {
        public MultiOption(String name) { super(name, false); }
    }

    public static final class TextValue extends Setting {
        public String value = "";
        private Consumer<String> setter;
        public TextValue(String name) { super(name); setter = v -> value = v; }
        public void bind(Supplier<String> getter, Consumer<String> setter) {
            this.pull = () -> value = Objects.toString(getter.get(), "");
            this.setter = setter; refresh();
        }
        public void set(String text) { value = text == null ? "" : text; setter.accept(value); }
        public String text() { return value; }
    }

    public static final class ColorValue extends Setting {
        public Color value = Color.WHITE;
        private Consumer<Color> setter;
        public ColorValue(String name) { super(name); setter = v -> value = v; }
        public void bind(Supplier<Color> getter, Consumer<Color> setter) {
            this.pull = () -> value = getter.get() == null ? Color.WHITE : getter.get();
            this.setter = setter; refresh();
        }
        public void set(Color color) { value = color == null ? Color.WHITE : color; setter.accept(value); }
        public String text() { return String.format(Locale.ROOT, "#%02X%02X%02X", value.getRed(), value.getGreen(), value.getBlue()); }
    }

    public static final class BindValue extends Setting {
        public KeyBind value = KeyBind.NONE;
        private Consumer<KeyBind> setter;
        public BindValue(String name) { super(name); setter = v -> value = v; }
        public void bind(Supplier<KeyBind> getter, Consumer<KeyBind> setter) {
            this.pull = () -> value = getter.get() == null ? KeyBind.NONE : getter.get();
            this.setter = setter; refresh();
        }
        public void set(KeyBind bind) { value = bind == null ? KeyBind.NONE : bind; setter.accept(value); }
        public String text() { return value.getDisplayName(); }
    }

    public static final class Button extends Setting {
        private final Runnable action;
        public Button(String name, Runnable action) { super(name); this.action = action == null ? () -> {} : action; }
        public void press() { action.run(); }
    }

    public static final class Mod {
        public final String name, desc;
        public final int category;
        public boolean enabled;
        public int key = -1;
        public final List<Setting> settings = new ArrayList<>();
        private final Modules.Entry source;

        private Mod(Modules.Entry source) {
            this.source = source;
            this.name = source.label();
            this.desc = source.description();
            this.category = switch (source.category()) {
                case "Combat" -> 0;
                case "Movement" -> 1;
                case "Visuals" -> 2;
                case "Player" -> 3;
                case "Themes" -> 6;
                case "Music" -> 7;
                default -> 4;
            };
            BindValue bind = new BindValue("Module Bind");
            bind.bind(() -> new KeyBind(source.bind()), value -> source.setBind(value.code()));
            settings.add(bind);
            for (var option : source.guiAllOptions()) settings.add(adapt(option));
            refresh();
        }
        public boolean hasSettings() { return !settings.isEmpty(); }
        public List<Setting> flat() { return EzraModel.flat(this); }
        public void refresh() {
            enabled = source.enabled();
            key = source.bind();
            for (Setting setting : settings) setting.refresh();
        }
        public void setEnabled(boolean value) { if (value != source.enabled()) source.toggle(); enabled = source.enabled(); }
        public void setBind(KeyBind value) { source.setBind(value.code()); refresh(); }
        public boolean hasBind() { return source.bind() >= 0; }
        public String keyDisplay() { return new KeyBind(source.bind()).getDisplayName(); }
    }

    private static Setting adapt(Modules.Option o) {
        Setting result;
        if (o.isGroup()) {
            Multi multi = new Multi(o.label());
            multi.bind(o.members());
            result = multi;
        } else if (o.isAction()) {
            result = new Button(o.label(), () -> o.next(1));
        } else if (o.isColor()) {
            ColorValue color = new ColorValue(o.label());
            color.bind(() -> new Color(o.argb(), true), v -> o.setColor(v.getRGB()));
            result = color;
        } else if (o.isKey()) {
            BindValue bind = new BindValue(o.label());
            bind.bind(() -> new KeyBind((int) o.number()), v -> o.setKey(v.code()));
            result = bind;
        } else if (!o.choices().isEmpty()) {
            Mode mode = new Mode(o.label(), 0, o.choices().toArray(String[]::new));
            mode.bind(o::value, o::select, o::choices);
            result = mode;
        } else if (o.isBoolean()) {
            Bool bool = new Bool(o.label(), o.enabled());
            bool.bind(o::enabled, o::setEnabled);
            result = bool;
        } else {
            double[] range = range(o);
            Slider slider = new Slider(o.label(), (float) o.number(), (float) range[0], (float) range[1], (float) range[2], "");
            slider.bind(o::number, v -> o.setFraction((v - range[0]) / (range[1] - range[0])));
            result = slider;
        }
        return result.showIf(o::isVisible);
    }

    private static double[] range(Modules.Option o) {
        return new double[] {o.min(), o.max(), o.step()};
    }

    public static final List<Mod> ALL = new ArrayList<>();

    static void load() {
        ALL.clear();
        for (var entry : Modules.all()) if (!entry.hidden() && entry.implemented()) ALL.add(new Mod(entry));
    }
    static void refreshFromTarget() { for (Mod mod : ALL) mod.refresh(); }

    public static List<Setting> rows(Mod mod) {
        List<Setting> out = new ArrayList<>();
        collect(mod.settings, out);
        return out;
    }
    private static void collect(List<Setting> in, List<Setting> out) {
        for (Setting s : in) {
            if (!s.isVisible()) continue;
            out.add(s);
            if (s instanceof Group g && g.open) collect(g.children, out);
        }
    }
    public static List<Setting> flat(Mod mod) {
        List<Setting> out = new ArrayList<>();
        flatten(mod.settings, out);
        return out;
    }
    private static void flatten(List<Setting> in, List<Setting> out) {
        for (Setting s : in) { out.add(s); if (s instanceof Group g) flatten(g.children, out); }
    }

    static boolean useMsdf() { return true; }
    static float weight() { return 0.03f; }
}
