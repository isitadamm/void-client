package voidclient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class ClickGui extends Screen {
    private static final String[] CATS = {"Combat", "Movement", "Render", "Fly", "Player", "Base Guard"};
    private int selected;
    ClickGui() { super(Text.literal("Void")); }

    private int left() { return width / 2 - 170; }
    private int top() { return height / 2 - 100; }
    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) {
        c.fill(0, 0, width, height, 0xA0050308);
    }

    @Override public void render(DrawContext c, int mx, int my, float d) {
        super.render(c, mx, my, d);
        int x = left(), y = top();
        c.fill(x - 1, y - 1, x + 341, y + 201, 0xFF7C4DFF);
        c.fill(x, y, x + 340, y + 200, 0xF20E0B16);
        c.fill(x, y, x + 90, y + 200, 0xFF16111F);
        c.drawText(textRenderer, "VOID", x + 14, y + 12, 0xFFB794FF, true);
        for (int i = 0; i < CATS.length; i++) {
            int ry = y + 34 + i * 24;
            if (i == selected) {
                c.fill(x + 6, ry, x + 84, ry + 20, 0xFF2B1F47);
                c.fill(x + 6, ry, x + 8, ry + 20, 0xFF9D6BFF);
            }
            c.drawText(textRenderer, CATS[i], x + 14, ry + 6, i == selected ? 0xFFFFFFFF : 0xFF8F889E, false);
        }
        int row = 0;
        for (Module m : Modules.ALL) {
            if (!m.category.equals(CATS[selected])) continue;
            int ry = y + 10 + row++ * 30, rx = x + 100;
            c.fill(rx, ry, rx + 230, ry + 28, in(mx, my, rx, ry, 230, 28) ? 0xFF231B34 : 0xFF191426);
            c.drawText(textRenderer, m.name, rx + 8, ry + 4, 0xFFFFFFFF, false);
            c.drawText(textRenderer, textRenderer.trimToWidth(m.info, 185), rx + 8, ry + 17, 0xFF8F889E, false);
            c.fill(rx + 200, ry + 6, rx + 222, ry + 16, m.enabled ? 0xFF8B5CF6 : 0xFF3A3448);
            int k = rx + (m.enabled ? 213 : 201);
            c.fill(k, ry + 7, k + 8, ry + 15, 0xFFFFFFFF);
        }
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y(); int button = click.button();
        int x = left(), y = top();
        for (int i = 0; i < CATS.length; i++)
            if (in(mx, my, x + 6, y + 34 + i * 24, 78, 20)) { selected = i; return true; }
        int row = 0;
        for (Module m : Modules.ALL) {
            if (!m.category.equals(CATS[selected])) continue;
            if (in(mx, my, x + 100, y + 10 + row++ * 30, 230, 28)) {
                if (button == 1 && m.name.equals("AutoAnchor")) client.setScreen(new AnchorScreen(this));
                else if (button == 1 && m.name.equals("CrystalAura")) client.setScreen(new CrystalScreen(this));
                else if (button == 1 && m.category.equals("Fly")) client.setScreen(new FlyScreen(m.name.equals("BoatFly"), this));
                else if (button == 1 && m.name.equals("HealthTags")) client.setScreen(new HealthScreen(this));
                else if (button == 1 && m.name.endsWith("ESP")) client.setScreen(new EspScreen(m.name.startsWith("Block"), this));
                else m.toggle();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override public boolean shouldPause() { return false; }
}
