package dev.phonemod.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.phonemod.client.PhoneModClient;
import dev.phonemod.client.PhoneState;
import dev.phonemod.client.config.PhoneConfig;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

public class PhoneScreen extends Screen {
    private static final int W = 150, H = 300;
    private static final int ACCENT = 0xFF9B5CFF, CARD = 0xE61C1A24, TEXT = 0xFFF4F2FA, DIM = 0xFFA7A2B8;
    private static final int[][] WALLPAPERS = {
            {0xFF2A1550, 0xFF0B0A10}, {0xFF14324A, 0xFF090B12},
            {0xFF4A1535, 0xFF100A0E}, {0xFF202024, 0xFF08080A}};
    private static final String[] NAMES = {"Violet", "Midnight", "Plum", "Charcoal"};

    private enum App { HOME, SETTINGS, WALLPAPER }

    private final PhoneConfig cfg = PhoneConfig.get();
    private App app = App.HOME, shown = App.SETTINGS;
    private float pull, appAnim;
    private boolean closing, binding, dragging;
    private long last = Util.getMillis();
    private float originX, originY, scale;

    public PhoneScreen() { super(Component.literal("Phone Mod")); }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float delta) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        long now = Util.getMillis();
        float step = Math.min(now - last, 50L);
        last = now;
        pull = clamp(pull + (closing ? -step : step) / 260f);
        appAnim = clamp(appAnim + (app == App.HOME ? -step : step) / 200f);
        PhoneState.set(ease(pull));
        if (closing && pull <= 0) { minecraft.setScreen(null); return; }

        layout();
        g.pose().pushMatrix();
        g.pose().translate(originX, originY);
        g.pose().scale(scale, scale);
        drawFrame(g);
        drawHome(g);
        if (appAnim > 0) {
            float t = ease(appAnim);
            g.pose().pushMatrix();
            g.pose().translate(W / 2f * (1 - t), H / 2f * (1 - t));
            g.pose().scale(t, t);
            drawApp(g);
            g.pose().popMatrix();
        }
        drawStatusAndNav(g);
        g.pose().popMatrix();
    }

    private void layout() {
        scale = Math.min(cfg.scale, (height - 8f) / H);
        float baseX = cfg.leftHand ? 16 : width - W * scale - 16;
        float baseY = height - H * scale - 4;
        originX = Math.max(0, Math.min(width - W * scale, baseX + cfg.offsetX));
        originY = Math.max(0, Math.min(height - H * scale, baseY + cfg.offsetY));
        originY += (1 - ease(pull)) * (height - originY);
    }

    private void drawFrame(GuiGraphics g) {
        Draw.round(g, -2, -2, W + 4, H + 4, 22, 0x449B5CFF);
        Draw.round(g, 0, 0, W, H, 20, 0xFF4B4857);
        Draw.round(g, 1, 1, W - 2, H - 2, 19, 0xFF050507);
        int[] wp = WALLPAPERS[Math.floorMod(cfg.wallpaper, WALLPAPERS.length)];
        Draw.gradient(g, 5, 5, W - 10, H - 10, 15, wp[0], wp[1]);
    }

    private void drawStatusAndNav(GuiGraphics g) {
        Draw.round(g, W / 2 - 22, 9, 44, 11, 5, 0xFF000000);
        Draw.round(g, W / 2 + 12, 12, 5, 5, 2, 0xFF1B2440);
        g.drawString(font, time(), 12, 11, TEXT, false);
        Draw.round(g, W - 29, 11, 16, 8, 2, 0xFF77728A);
        g.fill(W - 27, 13, W - 17, 17, TEXT);
        g.fill(W - 13, 13, W - 12, 17, 0xFF77728A);
        Draw.round(g, W / 2 - 26, H - 13, 52, 4, 2, TEXT);
    }

    private void drawHome(GuiGraphics g) {
        LocalDateTime t = LocalDateTime.now();
        g.pose().pushMatrix();
        g.pose().translate(W / 2f, 48);
        g.pose().scale(2.5f, 2.5f);
        g.drawCenteredString(font, time(), 0, 0, TEXT);
        g.pose().popMatrix();
        g.drawCenteredString(font, t.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.ENGLISH)), W / 2, 76, DIM);
        icon(g, 24, 112, "Settings", "⚙", 0xFF6B6680);
        icon(g, 90, 112, "Wallpaper", "✦", ACCENT);
    }

    private void icon(GuiGraphics g, int x, int y, String name, String glyph, int color) {
        Draw.gradient(g, x, y, 36, 36, 9, color, Draw.mix(color, 0xFF000000, 0.45f));
        g.drawCenteredString(font, glyph, x + 18, y + 14, TEXT);
        g.drawCenteredString(font, name, x + 18, y + 41, TEXT);
    }

    private void drawApp(GuiGraphics g) {
        Draw.round(g, 5, 5, W - 10, H - 10, 15, 0xFF100F16);
        g.drawString(font, "‹ Back", 12, 30, ACCENT, false);
        g.drawString(font, shown == App.SETTINGS ? "Settings" : "Wallpaper", 12, 46, TEXT, false);
        if (shown == App.SETTINGS) {
            row(g, 0, "Open key", binding ? "Press..." : PhoneModClient.openKey.getTranslatedKeyMessage().getString());
            row(g, 1, "Phone hand", cfg.leftHand ? "Left" : "Right");
            row(g, 2, "UI scale", Math.round(cfg.scale * 100) + "%");
            row(g, 3, "24-hour clock", cfg.clock24h ? "On" : "Off");
            row(g, 4, "Position", "Reset");
        } else {
            for (int i = 0; i < WALLPAPERS.length; i++) {
                row(g, i, NAMES[i], cfg.wallpaper == i ? "✔" : "");
                Draw.gradient(g, 84, rowY(i) + 4, 18, 18, 4, WALLPAPERS[i][0], WALLPAPERS[i][1]);
            }
        }
    }

    private static int rowY(int i) { return 62 + i * 30; }

    private void row(GuiGraphics g, int i, String label, String value) {
        Draw.round(g, 10, rowY(i), W - 20, 26, 7, CARD);
        g.drawString(font, label, 16, rowY(i) + 9, TEXT, false);
        g.drawString(font, value, W - 16 - font.width(value), rowY(i) + 9, ACCENT, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (closing || event.button() != 0) return false;
        double x = (event.x() - originX) / scale, y = (event.y() - originY) / scale;
        if (x < 0 || y < 0 || x > W || y > H) return false;
        if (binding) return true;
        if (y < 24) { dragging = true; return true; }
        if (y > H - 22) { app = App.HOME; return true; }
        if (app == App.HOME) {
            if (y >= 112 && y <= 162) {
                if (x >= 24 && x <= 60) open(App.SETTINGS);
                else if (x >= 90 && x <= 126) open(App.WALLPAPER);
            }
            return true;
        }
        if (y >= 26 && y <= 42 && x < 60) { app = App.HOME; return true; }
        int i = (int) Math.floor((y - 62) / 30);
        if (i < 0 || x < 10 || x > W - 10 || y > rowY(i) + 26) return true;
        if (shown == App.WALLPAPER && i < WALLPAPERS.length) cfg.wallpaper = i;
        else if (shown == App.SETTINGS) {
            switch (i) {
                case 0 -> binding = true;
                case 1 -> cfg.leftHand = !cfg.leftHand;
                case 2 -> cfg.scale = cfg.scale >= 1.15f ? 0.7f : cfg.scale + 0.1f;
                case 3 -> cfg.clock24h = !cfg.clock24h;
                case 4 -> { cfg.offsetX = 0; cfg.offsetY = 0; }
                default -> {}
            }
        }
        PhoneConfig.save();
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return false;
        cfg.offsetX += (float) dx;
        cfg.offsetY += (float) dy;
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging) { dragging = false; PhoneConfig.save(); }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (binding) {
            if (event.key() != GLFW.GLFW_KEY_ESCAPE) {
                PhoneModClient.openKey.setKey(InputConstants.getKey(event));
                KeyMapping.resetMapping();
                minecraft.options.save();
            }
            binding = false;
            return true;
        }
        if (PhoneModClient.openKey.matches(event)) { closing = !closing; return true; }
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            if (app != App.HOME) app = App.HOME; else closing = true;
            return true;
        }
        return false;
    }

    @Override
    public void removed() {
        PhoneState.reset();
        PhoneConfig.save();
    }

    private void open(App target) { app = target; shown = target; }
    private String time() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern(cfg.clock24h ? "HH:mm" : "h:mm", Locale.ENGLISH));
    }
    private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }
    private static float ease(float t) { return 1 - (1 - t) * (1 - t) * (1 - t); }
}
