package ru.nursultan.port.ui;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;
import ru.nursultan.port.Modules;

/**
 * Новое меню EzraDLC: панель функций в стиле клиента друга (широкие карточки с раскрывающимися настройками),
 * боковая панель категорий, поиск и избранное. Работает пальцем: тяни пустое место или полосу справа.
 */
public final class EzraMenuScreen extends Screen {
    private static final List<String> CATEGORIES = List.of("Все", "Combat", "Movement", "Visuals", "Player", "Miscellaneous", "Избранное");
    private static final Set<String> FAVORITES = new LinkedHashSet<>();

    private static final class Hit {
        float x, y, w, h;
        boolean content;
        boolean slider;
        Modules.Option option;
        float trackX, trackW;
        IntConsumer click;
    }

    private record Row(Modules.Option option, boolean member) {
    }

    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Float> expand = new HashMap<>();
    private final Set<String> opened = new LinkedHashSet<>();
    private EditBox search;
    private String query = "";
    private int category;
    private float scroll;
    private float scrollTarget;
    private float contentHeight;
    private long lastMs;
    private float cx;
    private float cy;
    private float cw;
    private float ch;
    private Modules.Option dragOption;
    private boolean scrollDrag;
    private boolean panning;
    private Hit pending;
    private float pressX;
    private float pressY;
    private Modules.Entry bindEntry;
    private Modules.Option bindOption;

    static {
        try {
            Path file = Modules.configsDir().resolveSibling("favorites.txt");
            if (Files.isRegularFile(file)) {
                FAVORITES.addAll(Files.readAllLines(file));
            }
        } catch (Exception ignored) {
            // favorites are optional
        }
    }

    public EzraMenuScreen() {
        super(Component.literal("EzraDLC beta"));
    }

    private static void saveFavorites() {
        try {
            Files.write(Modules.configsDir().resolveSibling("favorites.txt"), new ArrayList<>(FAVORITES));
        } catch (Exception ignored) {
            // not critical
        }
    }

    private float sc() {
        return 2.0f / (float) minecraft.getWindow().getGuiScale();
    }

    @Override
    protected void init() {
        search = new EditBox(font, 0, 0, 100, 14, Component.literal("Поиск"));
        search.setBordered(false);
        search.setMaxLength(40);
        search.setValue(query);
        search.setResponder(text -> {
            query = text;
            scrollTarget = 0;
        });
        addRenderableWidget(search);
    }

    // ------------------------------------------------------------ data

    private List<Modules.Entry> entries() {
        String q = query.toLowerCase(Locale.ROOT).trim();
        String cat = CATEGORIES.get(category);
        List<Modules.Entry> list = new ArrayList<>();
        for (Modules.Entry e : Modules.all()) {
            if (e.hidden() || !e.implemented()) {
                continue;
            }
            if (cat.equals("Избранное") ? !FAVORITES.contains(e.name()) : !cat.equals("Все") && !e.category().equals(cat)) {
                continue;
            }
            if (!q.isEmpty() && !e.label().toLowerCase(Locale.ROOT).contains(q) && !e.description().toLowerCase(Locale.ROOT).contains(q)) {
                continue;
            }
            list.add(e);
        }
        list.sort(Comparator.comparing(Modules.Entry::label));
        return list;
    }

    private static List<Row> rows(Modules.Entry e) {
        List<Row> out = new ArrayList<>();
        for (Modules.Option o : e.guiOptions()) {
            out.add(new Row(o, false));
            if (o.isGroup()) {
                for (Modules.Option m : o.members()) {
                    if (m.isVisible()) {
                        out.add(new Row(m, true));
                    }
                }
            }
        }
        return out;
    }

    private int count(String cat) {
        int n = 0;
        for (Modules.Entry e : Modules.all()) {
            if (e.hidden() || !e.implemented()) {
                continue;
            }
            if (cat.equals("Все") || (cat.equals("Избранное") ? FAVORITES.contains(e.name()) : e.category().equals(cat))) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------ drawing helpers

    private static int a(int alpha, int rgb) {
        return (Math.clamp(alpha, 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    private static int accent() {
        return UiShapes.ACCENT | 0xFF000000;
    }

    private Hit hit(float x, float y, float w, float h, boolean content, IntConsumer click) {
        Hit hit = new Hit();
        hit.x = x;
        hit.y = y;
        hit.w = w;
        hit.h = h;
        hit.content = content;
        hit.click = click;
        hits.add(hit);
        return hit;
    }

    private void toggle(GuiGraphics g, float x, float y, boolean on) {
        UiShapes.box(g, x, y, 30, 16, 8, on ? accent() : 0xFF2A2A32, a(0x28, 0xFFFFFF));
        UiShapes.box(g, x + (on ? 16 : 2), y + 2, 12, 12, 6, 0xFFFFFFFF, 0);
    }

    private static String fit(UiFont font, String text, float max) {
        if (font.width(text) <= max) {
            return text;
        }
        String t = text;
        while (t.length() > 1 && font.width(t + "…") > max) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "…";
    }

    private static String keyName(int code) {
        return code < 0 ? "—" : HudKeyNames.name(code);
    }

    // ------------------------------------------------------------ render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        long now = Util.getMillis();
        float dt = lastMs == 0 ? 0.016f : Math.min(0.1f, (now - lastMs) / 1000.0f);
        lastMs = now;
        hits.clear();
        float s = sc();
        float vw = width / s;
        float vh = height / s;
        g.fill(0, 0, width, height, 0x80000000);

        float W = Math.min(vw - 20, 790);
        float H = Math.min(vh - 20, 470);
        float x0 = (vw - W) / 2;
        float y0 = (vh - H) / 2;
        float sb = W < 620 ? 124 : 156;

        g.pose().pushMatrix();
        g.pose().scale(s, s);
        UiShapes.window(g, x0, y0, W, H, 14, 0xE60A0A0F, a(0x30, 0xFFFFFF));

        // sidebar
        LogoArt.draw(g, x0 + 12, y0 + 12, 38, 30, 255, false);
        UiFont.bold(16).draw(g, "EzraDLC", x0 + 56, y0 + 13, 0xFFFFFFFF);
        UiFont.regular(11).draw(g, "beta", x0 + 56, y0 + 31, 0xFF8A8A94);
        g.fill(Math.round(x0 + sb), Math.round(y0 + 12), Math.round(x0 + sb) + 1, Math.round(y0 + H - 12), a(0x1C, 0xFFFFFF));
        for (int i = 0; i < CATEGORIES.size(); i++) {
            float ry = y0 + 58 + i * 31;
            boolean sel = i == category;
            int index = i;
            if (sel) {
                UiShapes.box(g, x0 + 8, ry, sb - 16, 27, 8, a(0x30, accent()), a(0x66, accent()));
            }
            UiFont.medium(13).draw(g, CATEGORIES.get(i), x0 + 18, ry + 7, sel ? accent() : 0xFFB8B8C2);
            String n = String.valueOf(count(CATEGORIES.get(i)));
            UiFont.regular(11).draw(g, n, x0 + sb - 14 - UiFont.regular(11).width(n), ry + 8, 0xFF6C6C76);
            hit(x0 + 8, ry, sb - 16, 27, false, b -> {
                category = index;
                scrollTarget = 0;
                scroll = 0;
            });
        }

        // search
        float sx = x0 + sb + 14;
        float sy = y0 + 12;
        float sw = W - sb - 28;
        UiShapes.box(g, sx, sy, sw, 28, 9, 0xFF101016, a(0x24, 0xFFFFFF));
        if (query.isEmpty() && !search.isFocused()) {
            UiFont.regular(12).draw(g, "Поиск функций...", sx + 12, sy + 8, 0xFF6C6C76);
        }

        // content area
        cx = x0 + sb + 14;
        cy = y0 + 54;
        cw = W - sb - 28 - 8;
        ch = H - 54 - 12;
        List<Modules.Entry> list = entries();
        int cols = cw >= 560 ? 2 : 1;
        float colW = (cw - (cols - 1) * 12) / cols;
        float[] colY = new float[cols];
        scroll += (scrollTarget - scroll) * Math.min(1.0f, dt * 16.0f);

        g.enableScissor(Math.round(cx - 4), Math.round(cy), Math.round(cx + cw + 12), Math.round(cy + ch));
        for (Modules.Entry e : list) {
            List<Row> rows = rows(e);
            float exp = expand.getOrDefault(e.name(), 0.0f);
            float target = opened.contains(e.name()) ? 1.0f : 0.0f;
            exp += (target - exp) * Math.min(1.0f, dt * 14.0f);
            if (Math.abs(target - exp) < 0.01f) {
                exp = target;
            }
            expand.put(e.name(), exp);
            float full = rows.isEmpty() ? 0 : 10 + rows.size() * 26;
            float h = 54 + Math.round(full * exp);
            int c = 0;
            for (int i = 1; i < cols; i++) {
                if (colY[i] < colY[c]) {
                    c = i;
                }
            }
            float x = cx + c * (colW + 12);
            float y = cy - scroll + colY[c];
            colY[c] += h + 12;
            if (y + h < cy - 4 || y > cy + ch + 4) {
                continue;
            }
            drawCard(g, e, rows, x, y, colW, h, exp, target > 0);
        }
        g.disableScissor();
        contentHeight = 0;
        for (float v : colY) {
            contentHeight = Math.max(contentHeight, v);
        }
        float maxScroll = Math.max(0, contentHeight - ch);
        scrollTarget = Mth.clamp(scrollTarget, 0, maxScroll);
        scroll = Mth.clamp(scroll, 0, maxScroll);
        if (list.isEmpty()) {
            UiFont.regular(13).draw(g, "Ничего не найдено", cx + 8, cy + 10, 0xFF6C6C76);
        }
        if (maxScroll > 0) {
            float thumb = Math.max(24, ch * ch / contentHeight);
            float ty = cy + (ch - thumb) * (scroll / maxScroll);
            UiShapes.box(g, cx + cw + 6, ty, 4, thumb, 2, a(0x66, accent()), 0);
        }
        g.pose().popMatrix();

        search.setX(Math.round((sx + 30) * s));
        search.setY(Math.round((sy + 7) * s));
        search.setWidth(Math.round((sw - 42) * s));
        search.render(g, mouseX, mouseY, partial);
    }

    private void drawCard(GuiGraphics g, Modules.Entry e, List<Row> rows, float x, float y, float w, float h, float exp, boolean open) {
        boolean on = e.enabled();
        int acc = accent();
        UiShapes.box(g, x, y, w, h, 11, on ? a(0xF2, 0x121820 | 0) : 0xF2111116, on ? a(0x70, acc) : a(0x26, 0xFFFFFF));
        int textAlpha = on ? 255 : 150;
        UiFont.medium(14).draw(g, e.label(), x + 14, y + 11, a(textAlpha, 0xFFFFFF));
        UiFont desc = UiFont.regular(11);
        UiFont.regular(11).draw(g, fit(desc, e.description(), w - 120), x + 14, y + 30, a(on ? 190 : 120, 0x9A9AA6));

        float tx = x + w - 14 - 30;
        toggle(g, tx, y + 10, on);
        hit(tx, y + 10, 30, 16, true, b -> e.toggle());

        boolean fav = FAVORITES.contains(e.name());
        float fx = tx - 24;
        String star = fav ? "★" : "☆";
        g.pose().pushMatrix();
        g.pose().translate(fx, y + 11);
        g.pose().scale(1.5f, 1.5f);
        g.drawString(minecraft.font, star, 0, 0, fav ? 0xFFFFD34A : 0xFF6C6C76, false);
        g.pose().popMatrix();
        hit(fx - 2, y + 8, 22, 20, true, b -> {
            if (!FAVORITES.remove(e.name())) {
                FAVORITES.add(e.name());
            }
            saveFavorites();
        });

        boolean binding = bindEntry == e;
        String keyLabel = binding ? "..." : keyName(e.bind());
        float kw = Math.max(30, UiFont.regular(11).width(keyLabel) + 14);
        float kx = x + w - 14 - kw;
        UiShapes.box(g, kx, y + 30, kw, 16, 6, binding ? a(0x40, acc) : 0xFF1B1B22, binding ? acc : a(0x28, 0xFFFFFF));
        UiFont.regular(11).draw(g, keyLabel, kx + (kw - UiFont.regular(11).width(keyLabel)) / 2, y + 32, 0xFFB8B8C2);
        hit(kx, y + 30, kw, 16, true, b -> {
            bindEntry = binding ? null : e;
            bindOption = null;
        });

        if (!rows.isEmpty()) {
            hit(x, y, w - 90, 54, true, b -> {
                if (!opened.remove(e.name())) {
                    opened.add(e.name());
                }
            });
        }
        if (exp > 0.04f) {
            g.enableScissor(Math.round(x), Math.round(y + 50), Math.round(x + w), Math.round(y + h - 2));
            int alpha = Math.round(Math.round(exp * 8) / 8.0f * 255);
            g.fill(Math.round(x + 12), Math.round(y + 52), Math.round(x + w - 12), Math.round(y + 53), a(0x22, 0xFFFFFF));
            float ry = y + 58;
            for (Row row : rows) {
                drawOption(g, e, row, x, ry, w, alpha);
                ry += 26;
            }
            g.disableScissor();
        }
    }

    private void drawOption(GuiGraphics g, Modules.Entry e, Row row, float x, float y, float w, int alpha) {
        Modules.Option o = row.option();
        float lx = x + 14 + (row.member() ? 12 : 0);
        int acc = accent();
        UiFont font = UiFont.regular(12);
        if (o.isGroup()) {
            UiFont.medium(12).draw(g, o.label(), lx, y + 6, a(alpha, 0xE6E6EE));
            return;
        }
        font.draw(g, o.label(), lx, y + 6, a(alpha, 0xC8C8D2));
        float rx = x + w - 14;
        if (o.isBoolean()) {
            toggle(g, rx - 30, y + 4, o.enabled());
            hit(rx - 30, y + 4, 30, 16, true, b -> o.setEnabled(!o.enabled()));
        } else if (o.isAction()) {
            UiShapes.box(g, rx - 70, y + 3, 70, 18, 7, a(0x40, acc), a(0x70, acc));
            UiFont.regular(11).centered(g, "Выполнить", rx - 35, y + 6, a(alpha, 0xFFFFFF));
            hit(rx - 70, y + 3, 70, 18, true, b -> o.next(1));
        } else if (o.isColor()) {
            UiShapes.box(g, rx - 28, y + 5, 28, 14, 5, o.argb() | 0xFF000000, a(0x50, 0xFFFFFF));
        } else if (o.isKey()) {
            boolean binding = bindOption == o;
            String label = binding ? "..." : o.value();
            float kw = Math.max(40, font.width(label) + 14);
            UiShapes.box(g, rx - kw, y + 4, kw, 16, 6, binding ? a(0x40, acc) : 0xFF1B1B22, binding ? acc : a(0x28, 0xFFFFFF));
            font.draw(g, label, rx - kw + (kw - font.width(label)) / 2, y + 6, a(alpha, 0xE6E6EE));
            hit(rx - kw, y + 4, kw, 16, true, b -> {
                bindOption = binding ? null : o;
                bindEntry = null;
            });
        } else if (!o.choices().isEmpty()) {
            String value = o.value();
            float vw = font.width(value);
            UiShapes.box(g, rx - vw - 18, y + 3, vw + 18, 18, 7, 0xFF1B1B22, a(0x28, 0xFFFFFF));
            font.draw(g, value, rx - vw - 9, y + 6, a(alpha, acc));
            hit(rx - vw - 18, y + 3, vw + 18, 18, true, b -> o.next(b == 1 ? -1 : 1));
        } else {
            String value = o.value();
            float vw = font.width(value);
            font.draw(g, value, rx - vw, y + 6, a(alpha, 0xE6E6EE));
            float tx = x + w * 0.46f;
            float tw = Math.max(40, rx - vw - 14 - tx);
            UiShapes.box(g, tx, y + 10, tw, 4, 2, 0xFF26262E, 0);
            float fill = (float) Mth.clamp(o.fraction(), 0.0, 1.0);
            if (fill > 0.01f) {
                UiShapes.box(g, tx, y + 10, Math.max(4, tw * fill), 4, 2, acc, 0);
            }
            UiShapes.box(g, tx + tw * fill - 5, y + 7, 10, 10, 5, 0xFFFFFFFF, 0);
            Hit h = hit(tx - 6, y + 2, tw + 12, 20, true, b -> {
            });
            h.slider = true;
            h.option = o;
            h.trackX = tx;
            h.trackW = tw;
        }
    }

    // ------------------------------------------------------------ input

    private float vx(double v) {
        return (float) (v / sc());
    }

    private boolean inContent(float mx, float my) {
        return mx >= cx - 4 && mx <= cx + cw + 12 && my >= cy && my <= cy + ch;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        float mx = vx(click.x());
        float my = vx(click.y());
        int button = click.button();
        pressX = mx;
        pressY = my;
        pending = null;
        if (search != null && search.isMouseOver(click.x(), click.y())) {
            return super.mouseClicked(click, doubled);
        }
        if (cw > 0 && contentHeight > ch && mx >= cx + cw && mx <= cx + cw + 16 && my >= cy && my <= cy + ch) {
            scrollDrag = true;
            scrollToMouse(my);
            return true;
        }
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h && (!h.content || inContent(mx, my))) {
                if (h.slider) {
                    dragOption = h.option;
                    sliderTo(h, mx);
                    return true;
                }
                if (h.content) {
                    pending = h;
                    pendingButton = button;
                } else {
                    h.click.accept(button);
                }
                return true;
            }
        }
        if (inContent(mx, my)) {
            panning = true;
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    private int pendingButton;

    private void sliderTo(Hit h, float mx) {
        h.option.setFraction(Mth.clamp((mx - h.trackX) / h.trackW, 0.0f, 1.0f));
    }

    private void scrollToMouse(float my) {
        float max = Math.max(1, contentHeight - ch);
        float thumb = Math.max(24, ch * ch / contentHeight);
        float f = Mth.clamp((my - cy - thumb / 2) / Math.max(1, ch - thumb), 0.0f, 1.0f);
        scrollTarget = f * max;
        scroll = scrollTarget;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        float mx = vx(event.x());
        float my = vx(event.y());
        if (dragOption != null) {
            for (Hit h : hits) {
                if (h.slider && h.option == dragOption) {
                    sliderTo(h, mx);
                }
            }
            return true;
        }
        if (scrollDrag) {
            scrollToMouse(my);
            return true;
        }
        if (pending != null && Math.hypot(mx - pressX, my - pressY) > 6) {
            pending = null;
            panning = true;
        }
        if (panning) {
            float max = Math.max(0, contentHeight - ch);
            scrollTarget = Mth.clamp(scrollTarget - vx(dy), 0, max);
            scroll = scrollTarget;
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        boolean used = dragOption != null || scrollDrag || panning || pending != null;
        if (pending != null) {
            pending.click.accept(pendingButton);
        }
        pending = null;
        dragOption = null;
        scrollDrag = false;
        panning = false;
        return used || super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        float max = Math.max(0, contentHeight - ch);
        scrollTarget = Mth.clamp(scrollTarget - (float) vertical * 52.0f, 0, max);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent key) {
        int code = key.key();
        if (bindEntry != null || bindOption != null) {
            int value = code == GLFW.GLFW_KEY_ESCAPE || code == GLFW.GLFW_KEY_BACKSPACE || code == GLFW.GLFW_KEY_DELETE ? -1 : code;
            if (bindEntry != null) {
                bindEntry.setBind(value);
            } else {
                bindOption.setKey(value);
            }
            bindEntry = null;
            bindOption = null;
            return true;
        }
        if (search != null && search.isFocused()) {
            if (code == GLFW.GLFW_KEY_ESCAPE) {
                search.setFocused(false);
                setFocused(null);
                return true;
            }
            return super.keyPressed(key);
        }
        if (code == Modules.get("ClickGui").bind() || code == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        return super.charTyped(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
