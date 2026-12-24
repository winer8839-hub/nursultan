package ru.nursultan.port.ui;

import java.io.*;
import java.nio.file.*;
import java.util.List;
import ru.nursultan.port.Modules;

final class ConfigManager {
    static String normalizeName(String raw) {
        String name = raw.replaceAll("[^\\p{L}\\p{N} _-]", "").trim();
        return name.isEmpty() ? null : name;
    }
    static Path userConfigDirectory() { return Modules.configsDir(); }
    static Path systemDirectory() { return Modules.configsDir().getParent(); }
    private Path path(String name) { return Modules.configsDir().resolve(name + ".json"); }
    List<String> listUserConfigs() {
        if (!Files.isDirectory(Modules.configsDir())) return List.of();
        try (var files = Files.list(Modules.configsDir())) {
            return files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5)).sorted().toList();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    boolean exists(String name) { return Files.isRegularFile(path(name)); }
    void save(String name) {
        try { Files.createDirectories(Modules.configsDir()); Modules.saveConfig(path(name)); }
        catch (IOException e) { throw new UncheckedIOException(e); }
    }
    void load(String name) {
        try { Modules.loadConfig(path(name)); }
        catch (IOException e) { throw new UncheckedIOException(e); }
    }
    void saveAll() {} // loadConfig already persists
    void delete(String name) {
        try { Files.deleteIfExists(path(name)); }
        catch (IOException e) { throw new UncheckedIOException(e); }
    }
}
