package dobry.visuals;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Mouse;
import java.io.IOException;
import java.util.*;

public class Menu extends GuiScreen {
    static final String[] TABS = {"HUD", "World", "Other"};
    static String tab = "HUD";
    static DobryVisuals.Module selected;
    final Map<DobryVisuals.Module, Float> anim = new HashMap<>();
    final long opened = System.currentTimeMillis();
    DobryVisuals.Setting dragging;

    int left() { return width / 2 - 165; }
    int top() { return height / 2 - 105; }

    List<DobryVisuals.Module> shown() {
        List<DobryVisuals.Module> out = new ArrayList<>();
        for (DobryVisuals.Module m : DobryVisuals.MODULES.values())
            if (m.category.equals(tab)) out.add(m);
        return out;
    }

    @Override
    public void drawScreen(int mx, int my, float ticks) {
        drawDefaultBackground();
        float p = Math.min(1, (System.currentTimeMillis() - opened) / 250F);
        float slide = (1 - p) * (1 - p) * 40;
        int x = left(), y = top();
        GlStateManager.pushMatrix();
        GlStateManager.translate(0, slide, 0);

        Gfx.panel(x, y, 330, 210);
        Gfx.text("DobryVisuals §7Remaster 1.0.3", x + 8, y + 7, Gfx.accent());
        for (int i = 0; i < TABS.length; i++) {
            boolean active = TABS[i].equals(tab);
            Gfx.round(x + 8 + i * 46, y + 20, 42, 14, 5, active ? Gfx.accent() : 0x40FFFFFF);
            Gfx.text(TABS[i], x + 29 + i * 46 - Gfx.width(TABS[i]) / 2, y + 23, 0xFFFFFF);
        }

        List<DobryVisuals.Module> list = shown();
        for (int i = 0; i < list.size(); i++) {
            DobryVisuals.Module m = list.get(i);
            int ry = y + 40 + i * 15;
            float a = anim.getOrDefault(m, m.on ? 1F : 0F);
            a += ((m.on ? 1 : 0) - a) * .15F;
            anim.put(m, a);
            Gfx.round(x + 8, ry, 140, 13, 4, m == selected ? 0x50FFFFFF : 0x25FFFFFF);
            Gfx.text(m.name, x + 13, ry + 3, m.on ? 0xFFFFFF : 0x888888);
            Gfx.round(x + 124, ry + 3, 18, 7, 3.5, m.on ? Gfx.accent() : 0x60FFFFFF);
            Gfx.round(x + 124 + a * 11, ry + 3, 7, 7, 3.5, 0xFFFFFFFF);
        }

        if (selected != null) {
            Gfx.text(selected.name, x + 164, y + 40, Gfx.accent());
            if (selected.settings.length == 0) Gfx.text("Нет настроек", x + 164, y + 56, 0x888888);
            for (int i = 0; i < selected.settings.length; i++) {
                DobryVisuals.Setting s = selected.settings[i];
                int sy = y + 54 + i * 24;
                if (dragging == s && Mouse.isButtonDown(0)) {
                    float part = Math.max(0, Math.min(1, (mx - x - 164) / 150F));
                    s.value = s.min + (s.max - s.min) * part;
                    if (s.max - s.min >= 5 || s.name.equals("Rainbow")) s.value = Math.round(s.value);
                }
                float part = (s.value - s.min) / (s.max - s.min);
                String value = s.max - s.min >= 5 || s.name.equals("Rainbow")
                    ? String.valueOf((int) s.value) : String.format("%.2f", s.value);
                Gfx.text(s.name, x + 164, sy, 0xCCCCCC);
                Gfx.text(value, x + 314 - Gfx.width(value), sy, 0xFFFFFF);
                Gfx.round(x + 164, sy + 12, 150, 4, 2, 0x50FFFFFF);
                Gfx.round(x + 164, sy + 12, Math.max(4, 150 * part), 4, 2, Gfx.accent());
                Gfx.round(x + 160 + 150 * part, sy + 10, 8, 8, 4, 0xFFFFFFFF);
            }
        } else Gfx.text("Нажми на название", x + 164, y + 40, 0x888888);
        GlStateManager.popMatrix();
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        super.mouseClicked(mx, my, button);
        int x = left(), y = top();
        for (int i = 0; i < TABS.length; i++)
            if (mx >= x + 8 + i * 46 && mx < x + 50 + i * 46 && my >= y + 20 && my < y + 34) {
                tab = TABS[i];
                selected = null;
            }
        List<DobryVisuals.Module> list = shown();
        for (int i = 0; i < list.size(); i++) {
            int ry = y + 40 + i * 15;
            if (mx < x + 8 || mx > x + 148 || my < ry || my >= ry + 13) continue;
            DobryVisuals.Module m = list.get(i);
            selected = m;
            // переключатель справа вкл/выкл, название открывает настройки
            if (mx >= x + 118 && !m.name.equals("Theme")) m.on = !m.on;
        }
        if (selected != null)
            for (int i = 0; i < selected.settings.length; i++) {
                int sy = y + 54 + i * 24;
                if (mx >= x + 158 && mx <= x + 320 && my >= sy + 6 && my <= sy + 21)
                    dragging = selected.settings[i];
            }
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        super.mouseReleased(mx, my, state);
        dragging = null;
        DobryVisuals.save();
    }

    @Override
    public void onGuiClosed() { DobryVisuals.save(); }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
