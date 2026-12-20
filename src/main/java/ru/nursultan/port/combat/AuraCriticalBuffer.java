package ru.nursultan.port.combat;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;

/** Original critical-accuracy queue: retain ordering, release after 80 ms, flush before an attack. */
public final class AuraCriticalBuffer {
    private record Pending(Packet<?> packet, ChannelFutureListener listener, boolean flush, long time) {}
    private static final ArrayDeque<Pending> queue = new ArrayDeque<>();
    private static final ThreadLocal<Boolean> replaying = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static Connection connection;
    private static boolean armed;
    private static int cooldown;

    static void tick(Connection current, boolean enabled) {
        Connection target = null;
        List<Pending> due = null;
        synchronized (AuraCriticalBuffer.class) {
            if (current != connection) {
                queue.clear();
                connection = current;
                armed = false;
                cooldown = 0;
            }
            if (cooldown > 0) {
                cooldown--;
                armed = false;
            }
            target = connection;
            if (!enabled) {
                armed = false;
                if (!queue.isEmpty()) {
                    due = new ArrayList<>(queue);
                    queue.clear();
                }
            } else {
                long now = System.nanoTime();
                while (!queue.isEmpty() && now - queue.peekFirst().time >= 80_000_000L) {
                    if (due == null) due = new ArrayList<>();
                    due.add(queue.removeFirst());
                }
            }
        }
        sendAll(target, due);
    }

    static void arm(boolean value) {
        Connection target = null;
        List<Pending> due = null;
        synchronized (AuraCriticalBuffer.class) {
            armed = value && cooldown == 0 && connection != null && connection.isConnected();
            if (!armed && !queue.isEmpty()) {
                target = connection;
                due = new ArrayList<>(queue);
                queue.clear();
            }
        }
        sendAll(target, due);
    }

    static void flush(int delay) {
        Connection target;
        List<Pending> due = null;
        synchronized (AuraCriticalBuffer.class) {
            armed = false;
            cooldown = delay;
            target = connection;
            if (!queue.isEmpty()) {
                due = new ArrayList<>(queue);
                queue.clear();
            }
        }
        sendAll(target, due);
    }

    static synchronized void disconnect() {
        queue.clear();
        connection = null;
        armed = false;
        cooldown = 0;
    }

    public static boolean intercept(Connection sender, Packet<?> packet, ChannelFutureListener listener, boolean flush) {
        if (replaying.get()) return false;
        Connection target = null;
        List<Pending> due = null;
        synchronized (AuraCriticalBuffer.class) {
            if (sender != connection) return false;
            if (armed && cooldown == 0) {
                queue.addLast(new Pending(packet, listener, flush, System.nanoTime()));
                return true;
            }
            if (!queue.isEmpty()) {
                target = connection;
                due = new ArrayList<>(queue);
                queue.clear();
            }
        }
        sendAll(target, due);
        return false;
    }

    private static void sendAll(Connection conn, List<Pending> due) {
        if (due == null || due.isEmpty() || conn == null || !conn.isConnected()) return;
        replaying.set(Boolean.TRUE);
        try {
            for (Pending pending : due) {
                conn.send(pending.packet, pending.listener, pending.flush);
            }
        } finally {
            replaying.set(Boolean.FALSE);
        }
    }

    private AuraCriticalBuffer() {}
}
