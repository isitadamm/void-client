package voidclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/** Full-content GUI settings page opened from the module screen gear. */
final class GuiSettingsScreen extends Screen {
    private final Screen parent;
    static final int[] ACCENTS = {0xFFE88963, 0xFF72B9E6, 0xFF9E80D7, 0xFF78C49B, 0xFFE3C76B};
    static int accentIndex;
    static int scalePercent = 100;
    static boolean backgroundBlur;
    private int x, y, w, h;

    GuiSettingsScreen(Screen parent) {
        super(Text.literal("Void Client GUI Settings"));
        this.parent = parent;
    }

    private void layout() {
        w = Math.min(1040, (int)(width * 0.78)) * scalePercent / 100;
        h = Math.min(620, (int)(height * 0.82)) * scalePercent / 100;
        x = (width - w) / 2;
        y = (height - h) / 2;
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, backgroundBlur ? 0xD0000000 : 0xB0000000);
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        layout();
        int accent = ACCENTS[accentIndex];
        c.fill(x + 5, y + 8, x + w + 5, y + h + 8, 0x60000000);
        c.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF343941);
        c.fill(x, y, x + w, y + h, 0xFF131722);
        c.fill(x, y, x + w, y + 58, 0xFF171B28);
        c.drawText(textRenderer, "←", x + 22, y + 17, 0xFFE8EBF2, false);
        c.drawText(textRenderer, Text.literal("GUI SETTINGS").formatted(net.minecraft.util.Formatting.ITALIC), x + 60, y + 14, accent, false);
        c.drawText(textRenderer, "Personalize your interface", x + 60, y + 34, 0xFF9BA2B2, false);
        c.fill(x + w - 48, y + 12, x + w - 14, y + 46, 0xFF242A38);
        c.drawCenteredTextWithShadow(textRenderer, "×", x + w - 31, y + 21, 0xFFF0D8CE);

        int px = x + 72, py = y + 82, contentW = w - 112;
        c.fill(px, py, x + w - 20, y + h - 20, 0xFF1B202B);
        c.drawText(textRenderer, "THEME", px + 28, py + 18, 0xFFE8EBF2, false);
        c.drawText(textRenderer, "Choose the look of your client", px + 28, py + 36, 0xFF9BA2B2, false);
        int gap = 18, cardW = (contentW - 76 - gap) / 2, cardY = py + 62;
        drawThemeCard(c, px + 28, cardY, cardW, "MIDNIGHT", 1, accent);
        drawThemeCard(c, px + 28 + cardW + gap, cardY, cardW, "WORKSPACE", 0, accent);

        int controlsY = cardY + 118;
        c.drawText(textRenderer, Text.literal("ACCENT COLOR").formatted(net.minecraft.util.Formatting.ITALIC), px + 28, controlsY, 0xFFE8EBF2, false);
        for (int i = 0; i < ACCENTS.length; i++) {
            int cx = px + 30 + i * 38;
            c.fill(cx, controlsY + 24, cx + 24, controlsY + 48, ACCENTS[i]);
            if (i == accentIndex) c.fill(cx - 2, controlsY + 22, cx + 26, controlsY + 24, 0xFFFFFFFF);
        }

        int scaleY = controlsY + 84;
        c.drawText(textRenderer, Text.literal("MENU SCALE").formatted(net.minecraft.util.Formatting.ITALIC), px + 28, scaleY, 0xFFE8EBF2, false);
        c.drawText(textRenderer, scalePercent + "%", x + w - 100, scaleY, accent, false);
        int trackX = px + 28, trackW = contentW - 84, trackY = scaleY + 30;
        c.fill(trackX, trackY, trackX + trackW, trackY + 5, 0xFF353B4B);
        c.fill(trackX, trackY, trackX + trackW * (scalePercent - 70) / 50, trackY + 5, accent);
        int knobX = trackX + trackW * (scalePercent - 70) / 50;
        c.fill(knobX - 5, trackY - 5, knobX + 5, trackY + 10, 0xFFE8EBF2);

        int blurY = trackY + 50;
        c.drawText(textRenderer, "BACKGROUND BLUR", px + 28, blurY, 0xFFE8EBF2, false);
        c.drawText(textRenderer, backgroundBlur ? "ON" : "OFF", x + w - 103, blurY, accent, false);
        drawSwitch(c, x + w - 70, blurY - 3, backgroundBlur, accent);
        c.drawText(textRenderer, "VOID CLIENT  /  GUI SETTINGS", px + 28, y + h - 42, 0xFF9098AA, false);
    }

    private void drawThemeCard(DrawContext c, int x, int y, int w, String name, int theme, int accent) {
        boolean selected = ClickGui.theme == theme;
        c.fill(x, y, x + w, y + 98, selected ? 0xFF292533 : 0xFF151A25);
        c.fill(x + 10, y + 10, x + w - 10, y + 68, theme == 1 ? 0xFF282535 : 0xFF252A20);
        c.fill(x + 10, y + 68, x + w - 10, y + 70, selected ? accent : 0xFF343A48);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal(name).formatted(net.minecraft.util.Formatting.ITALIC), x + w / 2, y + 78, selected ? accent : 0xFFBEC4D1);
    }

    private void drawSwitch(DrawContext c, int x, int y, boolean on, int accent) {
        c.fill(x, y, x + 42, y + 18, on ? accent : 0xFF3A4050);
        int knob = on ? x + 23 : x + 3;
        c.fill(knob, y + 3, knob + 12, y + 15, 0xFFF1F0F2);
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        layout();
        int mx = (int)click.x(), my = (int)click.y();
        if (mx < x + 55 && my < y + 58) { client.setScreen(parent); return true; }
        if (mx >= x + w - 52 && my < y + 58) { client.setScreen(null); return true; }
        int px = x + 72, py = y + 82, contentW = w - 112;
        int gap = 18, cardW = (contentW - 76 - gap) / 2, cardY = py + 62;
        if (my >= cardY && my < cardY + 98) {
            ClickGui.theme = mx < px + 28 + cardW + gap / 2 ? 1 : 0;
            return true;
        }
        int controlsY = cardY + 118;
        if (my >= controlsY && my < controlsY + 52 && mx >= px + 28) {
            accentIndex = Math.max(0, Math.min(ACCENTS.length - 1, (mx - px - 30) / 38));
            return true;
        }
        int scaleY = controlsY + 84;
        if (my >= scaleY + 18 && my <= scaleY + 42) {
            int trackX = px + 28, trackW = contentW - 84;
            scalePercent = Math.max(70, Math.min(120, 70 + (mx - trackX) * 50 / Math.max(1, trackW)));
            return true;
        }
        int blurY = scaleY + 80;
        if (my >= blurY - 8 && my <= blurY + 24) { backgroundBlur = !backgroundBlur; return true; }
        return true;
    }

    @Override public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE || input.key() == GLFW.GLFW_KEY_BACKSPACE) {
            client.setScreen(parent);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override public boolean shouldPause() { return false; }
}

