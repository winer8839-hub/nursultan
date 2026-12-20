package ru.nursultan.port.extra;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import ru.nursultan.port.Modules;

/** Команды .find <ник> (координаты игрока) и .fakeplayer [ник], плюс модуль PlayerFinder. */
public final class ExtraCommands {
    private static String watch;
    private static boolean wasVisible;
    private static int ticks;

    private static final SuggestionProvider<ClientSuggestionProvider> NICKS = (ctx, builder) -> {
        Minecraft mc = Minecraft.getInstance();
        String rest = builder.getRemaining().toLowerCase(Locale.ROOT);
        if (mc.getConnection() != null) {
            for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
                String name = info.getProfile().name();
                if (name.toLowerCase(Locale.ROOT).startsWith(rest)) {
                    builder.suggest(name);
                }
            }
        }
        return builder.buildFuture();
    };

    private ExtraCommands() {
    }

    public static void init() {
        Modules.Entry module = Modules.implement("PlayerFinder");
        module.action("nearby", "Игроки рядом (координаты)", ExtraCommands::listNearby);
        ClientTickEvents.END_CLIENT_TICK.register(ExtraCommands::onTick);
    }

    public static void register(CommandDispatcher<ClientSuggestionProvider> dispatcher) {
        dispatcher.register(LiteralArgumentBuilder.<ClientSuggestionProvider>literal("find")
            .then(RequiredArgumentBuilder.<ClientSuggestionProvider, String>argument("nick", StringArgumentType.word())
                .suggests(NICKS)
                .executes(ctx -> {
                    find(StringArgumentType.getString(ctx, "nick"));
                    return 1;
                })));
        dispatcher.register(LiteralArgumentBuilder.<ClientSuggestionProvider>literal("fakeplayer")
            .executes(ctx -> {
                FakePlayerFeature.command(null);
                return 1;
            })
            .then(RequiredArgumentBuilder.<ClientSuggestionProvider, String>argument("nick", StringArgumentType.word())
                .executes(ctx -> {
                    FakePlayerFeature.command(StringArgumentType.getString(ctx, "nick"));
                    return 1;
                })));
    }

    static void say(String text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui != null) {
            mc.gui.getChat().addMessage(Component.literal("§f[EzraDLC] " + text));
        }
    }

    private static Player lookup(Minecraft mc, String nick) {
        for (Player player : mc.level.players()) {
            if (player.getName().getString().equalsIgnoreCase(nick)) {
                return player;
            }
        }
        return null;
    }

    private static String line(Minecraft mc, Player player) {
        var pos = player.blockPosition();
        String dimension = mc.level.dimension().identifier().getPath();
        return "§a" + player.getName().getString() + "§f: §a" + pos.getX() + " " + pos.getY() + " " + pos.getZ()
            + " §7(" + Math.round(mc.player.distanceTo(player)) + " блоков, " + dimension + ")";
    }

    private static void find(String nick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        if (nick.equalsIgnoreCase("off")) {
            watch = null;
            say("§7Слежение выключено.");
            return;
        }
        Player player = lookup(mc, nick);
        watch = nick;
        if (player != null) {
            wasVisible = true;
            say(line(mc, player));
            say("§7Слежу за ником, при выходе из зоны покажу. Выключить: .find off");
            return;
        }
        wasVisible = false;
        boolean online = false;
        if (mc.getConnection() != null) {
            for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
                if (info.getProfile().name().equalsIgnoreCase(nick)) {
                    online = true;
                }
            }
        }
        if (online) {
            say("§e" + nick + "§f онлайн, но далеко: сервер не присылает координаты игроков вне зоны прорисовки. "
                + "Как только он окажется рядом, я напишу его координаты.");
        } else {
            say("§cИгрока §f" + nick + "§c нет на сервере. Продолжаю следить: напишу, когда он появится рядом.");
        }
    }

    private static void listNearby() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        int count = 0;
        for (Player player : mc.level.players()) {
            if (player != mc.player && player.getId() != -4242) {
                say(line(mc, player));
                count++;
            }
        }
        if (count == 0) {
            say("§7Рядом игроков нет.");
        }
    }

    private static void onTick(Minecraft mc) {
        ticks++;
        if (watch == null || mc.level == null || mc.player == null || ticks % 20 != 0) {
            return;
        }
        Player player = lookup(mc, watch);
        if (player != null) {
            if (!wasVisible || ticks % 160 == 0) {
                say(line(mc, player));
            }
            wasVisible = true;
        } else if (wasVisible) {
            say("§7" + watch + " вышел из зоны видимости.");
            wasVisible = false;
        }
    }
}
