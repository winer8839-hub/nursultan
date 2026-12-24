package ru.nursultan.port.ui;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.*;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.util.Util;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;
import ru.nursultan.port.Modules;

/** Plays .ogg files from config/nursultan/music. */
public final class MusicFeature {
    private record Pcm(ShortBuffer data, int channels, int rate) {}
    private static Modules.Entry module;
    private static Modules.Option repeat, volume;
    private static CompletableFuture<Pcm> loading;
    private static int source, buffer, index;
    private static Path current;

    static Path folder() { return Modules.configsDir().resolveSibling("music"); }
    private static float length;
    static float length() { return length; }
    static Path track() { return current; }
    static float position() { return source == 0 ? -1 : AL10.alGetSourcef(source, AL11.AL_SEC_OFFSET); }

    public static void init() {
        module = Modules.implement("Music");
        repeat = module.bool("repeat", "Повтор", true);
        volume = module.number("volume", "Громкость", 60, 0, 100, 5);
        module.action("next", "Следующий трек", () -> { index++; stop(); });
        module.action("folder", "Открыть папку музыки", () -> {
            try { Files.createDirectories(folder()); Util.getPlatform().openPath(folder()); }
            catch (IOException ignored) {}
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> tick());
    }

    private static final String BUILT_IN = "Какая_Разница_-_Рассвет.ogg";
    private static void say(String text) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(net.minecraft.network.chat.Component.literal("[Music] " + text), false);
    }
    private static boolean builtIn() { return MusicFeature.class.getResource("/assets/nursultan/music/track.ogg") != null; }

    private static void tick() {
        if (!module.enabled()) { stop(); return; }
        if (source != 0 && !AL10.alIsSource(source)) source = buffer = 0; // sound engine was reloaded
        if (source != 0) {
            AL10.alSourcef(source, AL10.AL_GAIN, (float) volume.number() / 100f);
            AL10.alSourcei(source, AL10.AL_LOOPING, repeat.enabled() ? AL10.AL_TRUE : AL10.AL_FALSE);
            if (AL10.alGetSourcei(source, AL10.AL_SOURCE_STATE) == AL10.AL_STOPPED) module.toggle();
        } else if (loading == null) {
            List<Path> files = new java.util.ArrayList<>(files());
            if (builtIn()) files.add(0, folder().resolve(BUILT_IN));
            if (files.isEmpty()) {
                say("Положите файл .ogg в " + folder());
                module.toggle();
                return;
            }
            current = files.get(Math.floorMod(index, files.size()));
            Path file = current;
            loading = CompletableFuture.supplyAsync(() -> decode(file));
        } else if (loading.isDone()) {
            Pcm pcm = loading.exceptionally(e -> null).join();
            loading = null;
            if (pcm == null) { say("Не удалось прочитать файл. Нужен формат .ogg"); module.toggle(); return; }
            buffer = AL10.alGenBuffers();
            AL10.alBufferData(buffer, pcm.channels == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16, pcm.data, pcm.rate);
            length = (float) pcm.data.remaining() / pcm.channels / pcm.rate;
            LibCStdlib.free(pcm.data);
            source = AL10.alGenSources();
            AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
            AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
            AL10.alSourcef(source, AL10.AL_GAIN, (float) volume.number() / 100f);
            AL10.alSourcePlay(source);
            int error = AL10.alGetError();
            say(error == AL10.AL_NO_ERROR ? "Играет: " + current.getFileName() : "Ошибка звука OpenAL " + error);
        }
    }

    private static void stop() {
        if (loading != null) {
            loading.thenAccept(p -> { if (p != null) LibCStdlib.free(p.data); });
            loading = null;
        }
        if (source != 0) {
            AL10.alGetError();
            AL10.alSourceStop(source);
            AL10.alDeleteSources(source);
            AL10.alDeleteBuffers(buffer);
            source = buffer = 0;
        }
        current = null;
    }

    private static List<Path> files() {
        try {
            Files.createDirectories(folder());
            try (var list = Files.list(folder())) {
                return list.filter(p -> p.toString().toLowerCase().endsWith(".ogg")).sorted().toList();
            }
        } catch (IOException e) { return List.of(); }
    }

    private static Pcm decode(Path file) {
        ByteBuffer data = null;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            byte[] bytes;
            if (Files.isRegularFile(file)) bytes = Files.readAllBytes(file);
            else try (var in = MusicFeature.class.getResourceAsStream("/assets/nursultan/music/track.ogg")) {
                if (in == null) return null;
                bytes = in.readAllBytes();
            }
            data = MemoryUtil.memAlloc(bytes.length).put(bytes).flip();
            IntBuffer channels = stack.mallocInt(1), rate = stack.mallocInt(1);
            ShortBuffer pcm = STBVorbis.stb_vorbis_decode_memory(data, channels, rate);
            return pcm == null ? null : new Pcm(pcm, channels.get(0), rate.get(0));
        } catch (IOException e) {
            return null;
        } finally {
            if (data != null) MemoryUtil.memFree(data);
        }
    }
}
