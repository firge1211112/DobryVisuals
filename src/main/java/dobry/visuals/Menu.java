package dobry.visuals;

import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Mouse;

public class Menu extends GuiScreen {
    static final String[] TITLES = {"Комбат", "Движение", "Визуалы", "Миск", "Сервер"};
    static final String[][] COLUMNS = {
        {"TargetHUD", "TargetRing", "HitParticles", "Crosshair", "LowHP"},
        {"AutoSprint", "Trail", "JumpCircle", "Keys"},
        {"ChinaHat", "BlockOutline", "Fullbright", "Zoom", "Theme", "Radar"},
        {"Armor", "Inventory", "Potions", "Cooldowns"},
        {"Watermark", "Info", "ModuleList", "CPS"}};
    static DobryVisuals.Module opened;
    DobryVisuals.Setting dragging;
    // рамки ползунков, обновляются при отрисовке
    final int[] sliderY = new int[8];
    int sliderX;

    int columnWidth() { return Math.min(100, (width - 12) / 5); }
    int left() { return (width - columnWidth() * 5) / 2; }

    @Override
    public void drawScreen(int mx, int my, float ticks) {
        drawDefaultBackground();
        int w = columnWidth();
        for (int c = 0; c < 5; c++) {
            int x = left() + c * w + 2, y = 22;
            int h = 20 + COLUMNS[c].length * 15;
            for (String n : COLUMNS[c])
                if (DobryVisuals.m(n) == opened) h += opened.settings.length * 20;
            Gfx.panel(x, y, w - 4, h);
            Gfx.text(TITLES[c], x + (w - 4 - Gfx.width(TITLES[c])) / 2, y + 5, Gfx.accent());
            y += 18;
            for (String n : COLUMNS[c]) {
                DobryVisuals.Module m = DobryVisuals.m(n);
                if (m.on) Gfx.round(x + 2, y, w - 8, 13, 3, 0x80000000 | Gfx.color());
                Gfx.text(fontRenderer.trimStringToWidth(n, w - 16), x + 5, y + 3, m.on ? 0xFFFFFF : 0x999999);
                if (m.settings.length > 0) Gfx.text(m == opened ? "-" : "+", x + w - 13, y + 3, 0xFFFFFF);
                y += 15;
                if (m != opened) continue;
                sliderX = x + 5;
                int len = w - 14;
                for (int i = 0; i < m.settings.length; i++) {
                    DobryVisuals.Setting s = m.settings[i];
                    sliderY[i] = y;
                    if (dragging == s && Mouse.isButtonDown(0)) {
                        float part = Math.max(0, Math.min(1, (mx - sliderX) / (float) len));
                        s.value = s.min + (s.max - s.min) * part;
                        if (s.max - s.min >= 5 || s.name.equals("Rainbow")) s.value = Math.round(s.value);
                    }
                    float part = (s.value - s.min) / (s.max - s.min);
                    Gfx.text(fontRenderer.trimStringToWidth(s.name, len), sliderX, y, 0xCCCCCC);
                    Gfx.round(sliderX, y + 11, len, 4, 2, 0x60FFFFFF);
                    Gfx.round(sliderX, y + 11, Math.max(4, len * part), 4, 2, Gfx.accent());
                    y += 20;
                }
            }
        }
        Gfx.text("DobryVisuals §7Remaster   P - конфиги", left() + 2, 8, 0xFFFFFF);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        int w = columnWidth();
        // ползунки открытого модуля
        if (opened != null)
            for (int i = 0; i < opened.settings.length; i++)
                if (mx >= sliderX && mx <= sliderX + w - 14 && my >= sliderY[i] && my < sliderY[i] + 20) {
                    dragging = opened.settings[i];
                    return;
                }
        for (int c = 0; c < 5; c++) {
            int x = left() + c * w + 2, y = 40;
            for (String n : COLUMNS[c]) {
                DobryVisuals.Module m = DobryVisuals.m(n);
                if (mx >= x && mx < x + w - 4 && my >= y && my < y + 14) {
                    // "+" открывает настройки, остальная строка включает
                    if (m.settings.length > 0 && (mx > x + w - 18 || n.equals("Theme")))
                        opened = m == opened ? null : m;
                    else m.on = !m.on;
                    return;
                }
                y += 15;
                if (m == opened) y += m.settings.length * 20;
            }
        }
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        dragging = null;
        DobryVisuals.save();
    }

    @Override
    public void onGuiClosed() { DobryVisuals.save(); }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
