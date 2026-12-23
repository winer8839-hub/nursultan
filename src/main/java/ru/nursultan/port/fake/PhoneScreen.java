package ru.nursultan.port.fake;

import java.net.URI;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Телефон: главный экран, YouTube, браузер, калькулятор и заметки. Ссылки открываются в браузере устройства. */
public final class PhoneScreen extends Screen {
    private enum App { HOME, BROWSER, CALC, NOTES }

    private static String notes = "";
    private App app = App.HOME;
    private EditBox url;
    private EditBox noteBox;
    private String status = "";
    private String calc = "0";
    private double acc;
    private String op;
    private boolean fresh = true;

    private static final String[][] KEYS = {
        {"C", "+/-", "%", "/"}, {"7", "8", "9", "*"}, {"4", "5", "6", "-"}, {"1", "2", "3", "+"}, {"0", ".", "=", ""}
    };

    public PhoneScreen() {
        super(Component.literal("Телефон"));
    }

    private int ph() {
        return Math.min(height - 12, 300);
    }

    private int pw() {
        return Math.min(width - 12, (int) (ph() * 0.52f));
    }

    private int px() {
        return (width - pw()) / 2;
    }

    private int py() {
        return (height - ph()) / 2;
    }

    @Override
    protected void init() {
        url = new EditBox(font, px() + 12, py() + 62, pw() - 24, 18, Component.literal("URL"));
        url.setMaxLength(200);
        url.setValue("youtube.com");
        addRenderableWidget(url);
        noteBox = new EditBox(font, px() + 12, py() + 62, pw() - 24, 18, Component.literal("Заметка"));
        noteBox.setMaxLength(120);
        noteBox.setValue(notes);
        noteBox.setResponder(text -> notes = text);
        addRenderableWidget(noteBox);
        sync();
    }

    private void sync() {
        url.visible = app == App.BROWSER;
        noteBox.visible = app == App.NOTES;
        if (app == App.BROWSER) {
            setFocused(url);
        } else if (app == App.NOTES) {
            setFocused(noteBox);
        } else {
            setFocused(null);
        }
    }

    private static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private int appX(int i) {
        return px() + 14 + (i % 2) * ((pw() - 28) / 2 + 0);
    }

    private int appY(int i) {
        return py() + 44 + (i / 2) * (appSize() + 26);
    }

    private int appSize() {
        return (pw() - 28) / 2 - 10;
    }

    private void open(String raw) {
        String target = raw.trim();
        if (target.isEmpty()) {
            return;
        }
        if (!target.startsWith("http://") && !target.startsWith("https://")) {
            target = "https://" + target;
        }
        try {
            Util.getPlatform().openUri(URI.create(target));
            status = "Открыто в браузере устройства";
        } catch (RuntimeException e) {
            status = "Не удалось открыть ссылку";
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, 0xB0000000);
        int x = px();
        int y = py();
        int w = pw();
        int h = ph();
        g.fill(x - 4, y - 4, x + w + 4, y + h + 4, 0xFF2A2A30);
        g.fill(x, y, x + w, y + h, 0xFF08080C);
        g.fill(x + w / 2 - 14, y + 3, x + w / 2 + 14, y + 9, 0xFF000000);
        g.drawString(font, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), x + 8, y + 3, 0xFFFFFFFF, false);
        g.fill(x + w / 2 - 20, y + h - 8, x + w / 2 + 20, y + h - 5, 0xFF777777);
        switch (app) {
            case HOME -> renderHome(g, mx, my);
            case BROWSER -> renderBrowser(g, mx, my);
            case CALC -> renderCalc(g, mx, my);
            case NOTES -> g.drawString(font, "Заметки", x + 12, y + 30, 0xFFFFD34A, false);
        }
        if (!status.isEmpty()) {
            g.drawString(font, status, x + 12, y + h - 22, 0xFFAAAAAA, false);
        }
        super.render(g, mx, my, partial);
    }

    private void renderHome(GuiGraphics g, int mx, int my) {
        String[] names = {"YouTube", "Браузер", "Калькулятор", "Заметки"};
        int[] colors = {0xFFE02020, 0xFF2D6BFF, 0xFF5A5A66, 0xFFE8B52A};
        int s = appSize();
        for (int i = 0; i < 4; i++) {
            int ax = appX(i);
            int ay = appY(i);
            g.fill(ax, ay, ax + s, ay + s, hit(mx, my, ax, ay, s, s) ? colors[i] | 0xFF000000 : colors[i]);
            g.fill(ax, ay, ax + s, ay + 1, 0x55FFFFFF);
            int cx = ax + s / 2;
            int cy = ay + s / 2;
            switch (i) {
                case 0 -> {
                    for (int k = 0; k < 8; k++) {
                        g.fill(cx - 5 + k, cy - 8 + k, cx - 4 + k, cy + 8 - k, 0xFFFFFFFF);
                    }
                }
                case 1 -> {
                    g.fill(cx - 8, cy - 8, cx + 8, cy + 8, 0xFFFFFFFF);
                    g.fill(cx - 6, cy - 6, cx + 6, cy + 6, 0xFF2D6BFF);
                    g.fill(cx - 1, cy - 6, cx + 1, cy + 6, 0xFFFFFFFF);
                    g.fill(cx - 6, cy - 1, cx + 6, cy + 1, 0xFFFFFFFF);
                }
                case 2 -> g.drawString(font, "+ -", cx - 8, cy - 4, 0xFFFFFFFF, false);
                default -> {
                    g.fill(cx - 7, cy - 8, cx + 7, cy + 8, 0xFFFFFFFF);
                    for (int k = 0; k < 4; k++) {
                        g.fill(cx - 5, cy - 5 + k * 4, cx + 5, cy - 4 + k * 4, 0xFFAAAAAA);
                    }
                }
            }
            int tw = font.width(names[i]);
            g.drawString(font, names[i], ax + s / 2 - tw / 2, ay + s + 4, 0xFFFFFFFF, false);
        }
    }

    private void renderBrowser(GuiGraphics g, int mx, int my) {
        int x = px();
        int y = py();
        g.drawString(font, "Браузер", x + 12, y + 30, 0xFF7FB0FF, false);
        g.drawString(font, "Адрес сайта:", x + 12, y + 48, 0xFF999999, false);
        int bx = x + 12;
        int by = y + 88;
        boolean hover = hit(mx, my, bx, by, pw() - 24, 20);
        g.fill(bx, by, bx + pw() - 24, by + 20, hover ? 0xFF3C7BFF : 0xFF2D6BFF);
        g.drawString(font, "Открыть", bx + (pw() - 24) / 2 - font.width("Открыть") / 2, by + 6, 0xFFFFFFFF, false);
    }

    private void renderCalc(GuiGraphics g, int mx, int my) {
        int x = px();
        int y = py();
        int w = pw();
        g.fill(x + 10, y + 26, x + w - 10, y + 56, 0xFF15151C);
        g.drawString(font, calc.length() > 14 ? calc.substring(0, 14) : calc, x + w - 14 - font.width(calc.length() > 14 ? calc.substring(0, 14) : calc), y + 36, 0xFFFFFFFF, false);
        int cell = (w - 20) / 4;
        for (int r = 0; r < KEYS.length; r++) {
            for (int c = 0; c < 4; c++) {
                String key = KEYS[r][c];
                if (key.isEmpty()) {
                    continue;
                }
                int kx = x + 10 + c * cell;
                int ky = y + 64 + r * (cell - 2);
                boolean operator = c == 3 || key.equals("=");
                int base = operator ? 0xFFE8892A : key.equals("C") || key.equals("+/-") || key.equals("%") ? 0xFF55555F : 0xFF30303A;
                g.fill(kx + 1, ky + 1, kx + cell - 1, ky + cell - 3, hit(mx, my, kx, ky, cell, cell - 2) ? base + 0x101010 : base);
                g.drawString(font, key, kx + cell / 2 - font.width(key) / 2, ky + cell / 2 - 5, 0xFFFFFFFF, false);
            }
        }
    }

    private void press(String key) {
        switch (key) {
            case "C" -> {
                calc = "0";
                acc = 0;
                op = null;
                fresh = true;
            }
            case "+/-" -> calc = calc.startsWith("-") ? calc.substring(1) : calc.equals("0") ? calc : "-" + calc;
            case "%" -> calc = fmt(parse(calc) / 100.0);
            case "+", "-", "*", "/" -> {
                evaluate();
                op = key;
                fresh = true;
            }
            case "=" -> {
                evaluate();
                op = null;
                fresh = true;
            }
            case "." -> {
                if (fresh) {
                    calc = "0.";
                    fresh = false;
                } else if (!calc.contains(".")) {
                    calc += ".";
                }
            }
            default -> {
                if (fresh || calc.equals("0")) {
                    calc = key;
                    fresh = false;
                } else if (calc.length() < 14) {
                    calc += key;
                }
            }
        }
    }

    private static double parse(String s) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private static String fmt(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) {
            return "Ошибка";
        }
        return v == Math.rint(v) && Math.abs(v) < 1e12 ? Long.toString((long) v) : Double.toString(Math.round(v * 1e8) / 1e8);
    }

    private void evaluate() {
        double value = parse(calc);
        if (op == null) {
            acc = value;
        } else {
            acc = switch (op) {
                case "+" -> acc + value;
                case "-" -> acc - value;
                case "*" -> acc * value;
                default -> value == 0 ? Double.NaN : acc / value;
            };
        }
        calc = fmt(acc);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean twice) {
        double mx = click.x();
        double my = click.y();
        if (click.button() != 0) {
            return super.mouseClicked(click, twice);
        }
        if (hit(mx, my, px() + pw() / 2 - 24, py() + ph() - 12, 48, 12)) {
            if (app == App.HOME) {
                onClose();
            } else {
                app = App.HOME;
                status = "";
                sync();
            }
            return true;
        }
        if (app == App.HOME) {
            int s = appSize();
            for (int i = 0; i < 4; i++) {
                if (hit(mx, my, appX(i), appY(i), s, s)) {
                    status = "";
                    switch (i) {
                        case 0 -> open("https://www.youtube.com");
                        case 1 -> app = App.BROWSER;
                        case 2 -> app = App.CALC;
                        default -> app = App.NOTES;
                    }
                    sync();
                    return true;
                }
            }
        } else if (app == App.BROWSER) {
            if (hit(mx, my, px() + 12, py() + 88, pw() - 24, 20)) {
                open(url.getValue());
                return true;
            }
        } else if (app == App.CALC) {
            int cell = (pw() - 20) / 4;
            for (int r = 0; r < KEYS.length; r++) {
                for (int c = 0; c < 4; c++) {
                    if (!KEYS[r][c].isEmpty() && hit(mx, my, px() + 10 + c * cell, py() + 64 + r * (cell - 2), cell, cell - 2)) {
                        press(KEYS[r][c]);
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(click, twice);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
