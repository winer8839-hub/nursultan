package ru.nursultan.port;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

public final class Modules {
    private record Description(String name, String category, String description,boolean hidden,boolean premium) {}
    private static final Map<String, Entry> registry = new LinkedHashMap<>();
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static Path file;
    private static JsonObject saved = new JsonObject();
    static {
        try (var in = Modules.class.getResourceAsStream("/nursultan-catalog.json")) {
            var list = gson.fromJson(new InputStreamReader(Objects.requireNonNull(in), StandardCharsets.UTF_8), Description[].class);
            for (var row : list) registry.put(row.name, new Entry(row));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
    public static List<Entry> all() { return List.copyOf(registry.values()); }
    public static Entry get(String name) { return Objects.requireNonNull(registry.get(name), name); }
    public static Entry implement(String name) {
        Entry entry = get(name);
        entry.implemented = true;
        return entry;
    }
    public static final class Entry {
        private final Description row;
        private final Map<String, Option> settings = new LinkedHashMap<>();
        private boolean implemented, enabled;
        private int bind;
        private Entry(Description row) {
            this.row = row;
            bind = row.name.equals("ClickGui") ? 344 : -1;
        }
        public String name() { return row.name; }
        public String label() {
            StringBuilder label=new StringBuilder();
            for(int i=0;i<row.name.length();i++) {
                char letter=row.name.charAt(i);
                if(i>0 && Character.isUpperCase(letter) && !Character.isUpperCase(row.name.charAt(i-1))) label.append(' ');
                label.append(letter);
            }
            return label.toString();
        }
        public boolean hidden() {return row.hidden;}
        public boolean premium() {return row.premium;}
        public String category() { return row.category; }
        public String description() { return row.description; }
        public boolean implemented() { return implemented; }
        public boolean enabled() { return enabled; }
        public int bind() { return bind; }
        public void setBind(int code) {
            if (code >= -1 && code <= 348) { bind = code; save(); }
        }
        public void toggle() {
            if (!implemented) return;
            if (name().equals("ClickGui")) { NursultanClient.openMenu(); return; }
            enabled = !enabled;
            ru.nursultan.port.ui.NotificationHud.toggled(label(),enabled);
            save();
        }
        public List<Option> options() { return settings.values().stream().filter(o -> o.visible.getAsBoolean()).toList(); }
        public List<Option> allOptions() { return List.copyOf(settings.values()); }
        public List<Option> guiOptions() {
            return options().stream().filter(o->!o.key.startsWith("window.") &&
                    !(name().equals("Interface") && o.key.startsWith("windows."))).toList();
        }
        public List<Option> guiAllOptions() {
            Set<Option> grouped = new java.util.HashSet<>();
            for (Option o : settings.values()) grouped.addAll(o.members());
            return settings.values().stream().filter(o -> !o.key.startsWith("window.")
                    && !(name().equals("Interface") && o.key.startsWith("windows."))
                    && !grouped.contains(o)).toList();
        }
        public Option group(String key,String label,List<Option> members) {
            Option option=new Option(label,0,0,0,1,false);
            option.members=List.copyOf(members);
            option.choices=members.stream().map(Option::label).toList();
            return add(key,option);
        }
        public Option bool(String key, String label, boolean initial) {
            return add(key, new Option(label, initial ? 1 : 0, 0, 1, 1, true));
        }
        public Option action(String key,String label,Runnable action) {
            var option=new Option(label,0,0,0,1,false);option.action=action;return add(key,option);
        }
        public Option key(String key,String label,int initial) {
            Option option = new Option(label,initial,-1,348,1,false);
            option.binding = true;
            return add(key,option);
        }
        public Option color(String key,String label,int initial) {
            Option option=new Option(label,Integer.toUnsignedLong(initial),0,0xffffffffL,1,false);
            option.color=true;
            return add(key,option);
        }
        public Option number(String key, String label, double initial, double min, double max, double step) {
            return add(key, new Option(label, initial, min, max, step, false));
        }
        public Option choice(String key,String label,String initial,String... values) {
            List<String> choices = List.of(values);
            int index = choices.indexOf(initial);
            if (index < 0) throw new IllegalArgumentException(initial);
            Option option = new Option(label,index,0,choices.size()-1,1,false);
            option.choices = choices;
            return add(key,option);
        }
        private Option add(String key, Option option) {
            option.key=key;
            option.owner=this;
            if (settings.putIfAbsent(key, option) != null) throw new IllegalStateException(name() + "/" + key);
            return option;
        }
    }
    public static final class Option {
        private final String label;
        private Entry owner;
        private String key;
        private final double initial, min, max, step;
        private final boolean toggle;
        private double current;
        private int optionBind = -1;
        private boolean binding;
        private boolean color;
        private Runnable action;
        private List<String> choices = List.of();
        private List<Option> members=List.of();
        private java.util.function.BooleanSupplier visible = () -> true;
        private Option(String label,double initial,double min,double max,double step,boolean toggle) {
            this.label = label;
            this.initial = initial;
            this.min = min;
            this.max = max;
            this.step = step;
            this.current = initial;
            this.toggle = toggle;
        }
        private void update(double value) {
            if (Double.isFinite(value)) current = Math.clamp(min + Math.round((value - min) / step) * step, min, max);
        }
        public Entry owner() { return owner; }
        public String label() { return label; }
        public String key() { return key; }
        public String value() {
            if(color)return String.format(java.util.Locale.ROOT,"#%08X",argb());
            if(isGroup()) return members.stream().filter(Option::enabled).map(Option::label).collect(java.util.stream.Collectors.joining(", "));
            if (!choices.isEmpty()) return choices.get((int)current);
            if (binding) {
                int code = (int)current;
                return code < 0 ? "Нет" : ru.nursultan.port.ui.HudKeyNames.name(code);
            }
            if (toggle) return enabled() ? "Вкл" : "Выкл";
            return java.math.BigDecimal.valueOf(current).setScale(4,java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        }
        public boolean enabled() { return current != 0; }
        public boolean isKey() { return binding; }
        public boolean isNumber() { return !toggle && !binding && !color && action==null && choices.isEmpty() && !isGroup(); }
        public boolean isAction(){return action!=null;}
        public boolean isColor() {return color;}
        public int argb() {return (int)(long)current;}
        public void setColor(int argb) {if(color){current=Integer.toUnsignedLong(argb);save();}}
        public boolean isGroup() {return !members.isEmpty();}
        public boolean selected(String choice) {
            return isGroup()?members.stream().anyMatch(o->o.label.equals(choice) && o.enabled()):value().equals(choice);
        }
        public boolean isBoolean() { return toggle; }
        public List<String> choices() { return choices; }
        public List<Option> members() { return members; }
        public double fraction() { return max==min ? 0 : (current-min)/(max-min); }
        public void setFraction(double fraction) {
            if(isNumber()) {update(min+Math.clamp(fraction,0,1)*(max-min));save();}
        }
        public void select(String choice) {
            if(isGroup()) {members.stream().filter(o->o.label.equals(choice)).findFirst().ifPresent(o->o.next(1));return;}
            int index=choices.indexOf(choice);
            if(index>=0) {current=index;save();}
        }
        public Option visibleWhen(java.util.function.BooleanSupplier test) { visible=test; return this; }
        public boolean isVisible() { return visible.getAsBoolean(); }
        public int bind() { return optionBind; }
        public void setBind(int code) {
            if (toggle && code >= -1 && code <= 348) { optionBind = code; save(); }
        }
        public void setEnabled(boolean value) {
            if (toggle && enabled() != value) {
                update(value ? 1 : 0);
                ru.nursultan.port.ui.NotificationHud.toggled(label, enabled());
                save();
            }
        }
        public void reset() {
            current = initial;
            save();
        }
        public void setKey(int code) {
            if (binding && code >= -1 && code <= 348) { current=code; save(); }
        }
        public double number() { return current; }
        public double min() { return min; }
        public double max() { return max; }
        public double step() { return step; }
        public void next(int direction) {
            if(action!=null){action.run();return;}
            if (!choices.isEmpty()) current=Math.floorMod((int)current+Integer.signum(direction),choices.size());
            else update(toggle ? 1-current : current+Integer.signum(direction)*step);
            if(toggle) ru.nursultan.port.ui.NotificationHud.toggled(label,enabled());
            save();
        }
    }
    public static Path configsDir() {
        return FabricLoader.getInstance().getConfigDir().resolve("nursultan/configs");
    }

    public static void resetAll() {
        for (var e : registry.values()) {
            e.enabled = false;
            e.bind = e.name().equals("ClickGui") ? 344 : -1;
            ru.nursultan.port.ui.UiBindPopup.setHold(e, false);
            for (var opt : e.settings.values()) {
                opt.current = opt.initial;
                opt.optionBind = -1;
                ru.nursultan.port.ui.UiBindPopup.setHold(opt, false);
            }
        }
        save();
    }

    public static void load() {
        file = FabricLoader.getInstance().getConfigDir().resolve("nursultan.json");
        if (!Files.isRegularFile(file)) return;
        try (var reader = Files.newBufferedReader(file)) {
            saved = JsonParser.parseReader(reader).getAsJsonObject();
            apply(saved);
        } catch (IOException | RuntimeException ex) {
            LoggerFactory.getLogger("Nursultan").warn("Could not load settings", ex);
        }
    }
    public static void saveConfig(Path target) throws IOException {
        JsonObject root = new JsonObject();
        snapshot(root);
        writeJson(target, root);
    }
    public static void loadConfig(Path source) throws IOException {
        try (var reader = Files.newBufferedReader(source, StandardCharsets.UTF_8)) {
            JsonObject parsed = JsonParser.parseReader(reader).getAsJsonObject();
            saved = parsed;
            apply(parsed);
            save();
        }
    }
    private static void apply(JsonObject source) {
        for (var e : registry.values()) {
            if (!(source.get(e.name()) instanceof JsonObject row)) continue;
            if (row.get("key") instanceof JsonPrimitive key && key.isNumber())
                e.bind = Math.clamp(key.getAsInt(), -1, 348);
            if (e.implemented && !e.name().equals("ClickGui") && row.get("enabled") instanceof JsonPrimitive value && value.isBoolean())
                e.enabled = value.getAsBoolean();
            if (row.get("optionBinds") instanceof JsonObject optBinds) {
                e.settings.forEach((id, opt) -> {
                    if (opt.toggle && optBinds.get(id) instanceof JsonPrimitive k && k.isNumber()) {
                        opt.optionBind = Math.clamp(k.getAsInt(), -1, 348);
                    }
                });
            }
            if (!(row.get("settings") instanceof JsonObject settings)) continue;
            e.settings.forEach((id,opt) -> {
                if(opt.isGroup()) return;
                if (!(settings.get(id) instanceof JsonPrimitive v)) return;
                if (opt.toggle && v.isBoolean()) opt.update(v.getAsBoolean() ? 1 : 0);
                if (!opt.choices.isEmpty() && v.isString() && opt.choices.contains(v.getAsString()))
                    opt.update(opt.choices.indexOf(v.getAsString()));
                if (!opt.toggle && v.isNumber()) opt.update(v.getAsDouble());
            });
        }
    }
    private static void snapshot(JsonObject target) {
        for (var e : registry.values()) {
            if (!e.implemented) continue;
            var row = target.get(e.name()) instanceof JsonObject obj ? obj : new JsonObject();
            row.addProperty("enabled",e.enabled);
            row.addProperty("key",e.bind);
            var settings = row.get("settings") instanceof JsonObject obj ? obj : new JsonObject();
            var optBinds = new JsonObject();
            e.settings.forEach((id,opt) -> {
                if(opt.isGroup()) return;
                if (opt.toggle) {
                    settings.addProperty(id,opt.enabled());
                    if (opt.optionBind >= 0) optBinds.addProperty(id, opt.optionBind);
                }
                else if (!opt.choices.isEmpty()) settings.addProperty(id,opt.value());
                else settings.addProperty(id,opt.number());
            });
            row.add("settings",settings);
            if (!optBinds.isEmpty()) row.add("optionBinds", optBinds);
            else row.remove("optionBinds");
            target.add(e.name(),row);
        }
    }
    private static void save() {
        if (file == null) return;
        snapshot(saved);
        try {
            writeJson(file, saved);
        } catch (IOException ex) {
            LoggerFactory.getLogger("Nursultan").warn("Could not save settings", ex);
        }
    }
    private static void writeJson(Path target, JsonObject root) throws IOException {
        Files.createDirectories(target.getParent());
        Path tmp = Files.createTempFile(target.getParent(),"nursultan-", ".tmp");
        try {
            Files.writeString(tmp, gson.toJson(root), StandardCharsets.UTF_8);
            try { Files.move(tmp,target,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(tmp,target,StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(tmp); }
    }
    private Modules() {}
}
