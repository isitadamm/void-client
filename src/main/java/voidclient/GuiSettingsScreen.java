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
    static int scalePercent = 90;
    static boolean backgroundBlur;
    private int x, y, w, h;

    GuiSettingsScreen(Screen parent) {
        super(Text.literal("Void Client GUI Settings"));
        this.parent = parent;
    }

    private void layout() {
        w = (int)(Math.min(925,width * 0.755) * scalePercent / 100.0);
        h = (int)(Math.min(572,height * 0.83) * scalePercent / 100.0);
        x = (width - w) / 2;
        y = (height - h) / 2;
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, backgroundBlur ? 0xE90B101A : 0xE60B101A);
        for (int i=0;i<46;i++) {
            int sx=Math.floorMod(i*97+31,width), sy=Math.floorMod(i*53+17,height);
            c.fill(sx,sy,sx+1,sy+1,(i%4==0)?0x508E9AAF:0x28798A9C);
        }
    }

    @Override public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        layout();
        int accent = ACCENTS[accentIndex];
        rounded(c,x+5,y+8,w,h,12,0x60000000);
        rounded(c,x-1,y-1,w+2,h+2,12,0xFF252A35);
        rounded(c,x,y,w,h,11,0xFF1A1F2B);
        rounded(c,x,y,w,60,11,0xFF171B27);
        c.fill(x+12,y+49,x+w-12,y+60,0xFF171B27);
        rounded(c,x+18,y+14,40,34,8,0xFF202532);
        c.drawCenteredTextWithShadow(textRenderer, "←", x + 38, y + 24, 0xFFE8EBF2);
        c.drawText(textRenderer, Text.literal("GUI SETTINGS").formatted(net.minecraft.util.Formatting.ITALIC), x + 70, y + 13, accent, false);
        c.drawText(textRenderer, "Personalize your interface", x + 70, y + 33, 0xFF9BA2B2, false);
        rounded(c,x+w-54,y+14,36,34,8,0xFF242A38);
        c.drawCenteredTextWithShadow(textRenderer, "×", x + w - 36, y + 24, 0xFFF0D8CE);

        int px = x + 85, py = y + 82, contentW = w - 170;
        c.drawText(textRenderer, Text.literal("THEME").formatted(net.minecraft.util.Formatting.ITALIC), px, py + 8, 0xFFE8EBF2, false);
        c.drawText(textRenderer, "Choose the look of your client", px, py + 27, 0xFF9BA2B2, false);
        int gap = 18, cardW = (contentW - gap) / 2, cardY = py + 49;
        drawThemeCard(c, px, cardY, cardW, "MIDNIGHT", 1, accent);
        drawThemeCard(c, px + cardW + gap, cardY, cardW, "WORKSPACE", 0, accent);

        int controlsY = cardY + 136;
        c.drawText(textRenderer, Text.literal("ACCENT COLOR").formatted(net.minecraft.util.Formatting.ITALIC), px, controlsY, 0xFFE8EBF2, false);
        for (int i = 0; i < ACCENTS.length; i++) {
            int cx = px + 2 + i * 46;
            rounded(c,cx,controlsY + 24,28,28,14,ACCENTS[i]);
            if (i == accentIndex) rounded(c,cx-3,controlsY+21,34,34,17,0xFFEAEAF0);
            if (i == accentIndex) rounded(c,cx,controlsY+24,28,28,14,ACCENTS[i]);
        }

        int scaleY = controlsY + 83;
        c.drawText(textRenderer, Text.literal("MENU SCALE").formatted(net.minecraft.util.Formatting.ITALIC), px, scaleY, 0xFFE8EBF2, false);
        c.drawText(textRenderer, scalePercent + "%", x + w - 102, scaleY, accent, false);
        int trackX = px, trackW = contentW, trackY = scaleY + 25;
        rounded(c,trackX,trackY,trackW,5,3,0xFF353B4B);
        rounded(c,trackX,trackY,trackW * (scalePercent - 70) / 30,5,3,accent);
        int knobX = trackX + trackW * (scalePercent - 70) / 30;
        rounded(c,knobX-8,trackY-5,16,16,8,0xFFE8EBF2);

        int blurY = trackY + 42;
        c.drawText(textRenderer, "BACKGROUND BLUR", px, blurY, 0xFFE8EBF2, false);
        c.drawText(textRenderer, backgroundBlur ? "ON" : "OFF", x + w - 122, blurY, accent, false);
        drawSwitch(c, x + w - 94, blurY - 5, backgroundBlur, accent);
        c.drawText(textRenderer, "VOID CLIENT  /  GUI SETTINGS", px, y + h - 54, 0xFF9098AA, false);
    }

    private void drawThemeCard(DrawContext c, int x, int y, int w, String name, int theme, int accent) {
        boolean selected = ClickGui.theme == theme;
        rounded(c,x,y,w,106,7,selected?0xFF151A24:0xFF151A24);
        rounded(c,x+10,y+10,w-20,68,4,theme==1?0xFF282535:0xFF252A20);
        c.drawCenteredTextWithShadow(textRenderer, Text.literal(name).formatted(net.minecraft.util.Formatting.ITALIC), x + w / 2, y + 84, selected ? accent : 0xFFDEE0E6);
    }

    private void drawSwitch(DrawContext c, int x, int y, boolean on, int accent) {
        rounded(c,x,y,52,22,11,on?accent:0xFF3A4050);
        rounded(c,on?x+30:x+3,y+3,16,16,8,0xFFF1F0F2);
    }

    private static void rounded(DrawContext c,int x,int y,int w,int h,int radius,int color){
        if(w<=0||h<=0)return;
        int r=Math.max(0,Math.min(radius,Math.min(w/2,h/2)));
        if(r==0){c.fill(x,y,x+w,y+h,color);return;}
        c.fill(x,y+r,x+w,y+h-r,color);
        for(int row=0;row<r;row++){
            double inner=r-row;
            int inset=r-(int)Math.floor(Math.sqrt((double)r*r-inner*inner));
            c.fill(x+inset,y+row,x+w-inset,y+row+1,color);
            c.fill(x+inset,y+h-1-row,x+w-inset,y+h-row,color);
        }
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        layout();
        int mx = (int)click.x(), my = (int)click.y();
        if (mx < x + 55 && my < y + 58) { client.setScreen(parent); return true; }
        if (mx >= x + w - 52 && my < y + 58) { client.setScreen(null); return true; }
        int px = x + 85, py = y + 82, contentW = w - 170;
        int gap = 18, cardW = (contentW - gap) / 2, cardY = py + 49;
        if (my >= cardY && my < cardY + 106 && mx >= px && mx < px + contentW) {
            ClickGui.theme = mx < px + cardW + gap / 2 ? 1 : 0;
            return true;
        }
        int controlsY = cardY + 136;
        if (my >= controlsY + 18 && my < controlsY + 58 && mx >= px && mx < px + 240) {
            accentIndex = Math.max(0, Math.min(ACCENTS.length - 1, (mx - px) / 46));
            return true;
        }
        int scaleY = controlsY + 83;
        if (my >= scaleY + 18 && my <= scaleY + 42) {
            int trackX = px, trackW = contentW;
            scalePercent = Math.max(70, Math.min(100, 70 + (mx - trackX) * 30 / Math.max(1, trackW)));
            return true;
        }
        int blurY = scaleY + 67;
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

