package dobry.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.*;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.input.Keyboard;
import java.io.*;
import java.nio.file.Files;
import java.util.*;

@Mod.EventBusSubscriber(modid = "dobryvisuals", value = Side.CLIENT)
public class Plus {
    static String uid;
    static int combo;
    static long comboTime;

    static File file(String name) {
        return new File(new File(Minecraft.getMinecraft().gameDir, "config"), name);
    }

    // UID создаётся при первом запуске и сохраняется в файле
    static String uid() {
        if (uid != null) return uid;
        try {
            File f = file("dobry_uid.txt");
            if (f.exists()) uid = new String(Files.readAllBytes(f.toPath()), "UTF-8").trim();
            else {
                uid = "DV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                f.getParentFile().mkdirs();
                Files.write(f.toPath(), uid.getBytes("UTF-8"));
            }
        } catch (IOException e) { uid = "DV-ERROR"; }
        return uid;
    }

    static String config(int slot, boolean save) {
        File f = file("dobry_cfg" + slot + ".properties");
        Properties p = new Properties();
        try {
            if (!save) {
                if (!f.exists()) return "Слот " + slot + " пуст";
                try (InputStream in = new FileInputStream(f)) { p.load(in); }
            }
            for (DobryVisuals.Module m : DobryVisuals.MODULES.values()) {
                if (save) p.setProperty(m.name, String.valueOf(m.on));
                else m.on = Boolean.parseBoolean(p.getProperty(m.name, String.valueOf(m.on)));
                for (DobryVisuals.Setting s : m.settings) {
                    String key = m.name + "." + s.name;
                    if (save) p.setProperty(key, String.valueOf(s.value));
                    else s.value = Float.parseFloat(p.getProperty(key, String.valueOf(s.value)));
                }
            }
            if (save) try (OutputStream out = new FileOutputStream(f)) { p.store(out, "DobryVisuals"); }
            else DobryVisuals.save();
        } catch (IOException | NumberFormatException e) { return "Ошибка слота " + slot; }
        return "Слот " + slot + (save ? " сохранён" : " загружен");
    }

    static void sound(SoundEvent s, float pitch) {
        Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(s, pitch));
    }

    @SubscribeEvent
    public static void open(GuiOpenEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getGui() != null && e.getGui().getClass() == GuiMainMenu.class) e.setGui(new PsMenu(false));
        if (e.getGui() instanceof GuiGameOver && mc.player != null)
            mc.player.sendMessage(new TextComponentString("§dСмерть: " + (int) mc.player.posX
                + " " + (int) mc.player.posY + " " + (int) mc.player.posZ));
    }

    @SubscribeEvent
    public static void key(InputEvent.KeyInputEvent e) {
        if (Keyboard.getEventKeyState() && Keyboard.getEventKey() == Keyboard.KEY_P)
            Minecraft.getMinecraft().displayGuiScreen(new PsMenu(true));
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent e) {
        if (e.getEntityPlayer() != Minecraft.getMinecraft().player) return;
        long now = System.currentTimeMillis();
        combo = now - comboTime < 3000 ? combo + 1 : 1;
        comboTime = now;
    }

    @SubscribeEvent
    public static void hud(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.player == null) return;
        if (mc.player.hurtTime > 0) combo = 0;
        if (combo < 2 || System.currentTimeMillis() - comboTime > 3000) return;
        String s = "COMBO x" + combo;
        Gfx.text(s, (e.getResolution().getScaledWidth() - Gfx.width(s)) / 2.0,
            e.getResolution().getScaledHeight() / 2.0 + 14, Gfx.accent());
    }

    // Главное меню
    static class PsMenu extends GuiScreen {
        final boolean configs;
        String message = "";

        PsMenu(boolean configs) { this.configs = configs; }

        String[] tiles() {
            return configs
                ? new String[]{"Save 1", "Load 1", "Save 2", "Load 2", "Назад"}
                : new String[]{"Игра", "Сеть", "Настройки", "Конфиги", "Выход"};
        }

        @Override
        public void drawScreen(int mx, int my, float ticks) {
            drawGradientRect(0, 0, width, height, 0xFF15101F, 0xFF050508);
            String title = "DOBRY VISUALS";
            Gfx.text(title, (width - Gfx.width(title)) / 2.0, height / 2 - 78, Gfx.accent());
            String[] names = tiles();
            for (int i = 0; i < names.length; i++) {
                int y = height / 2 - 60 + i * 24;
                boolean hover = Math.abs(mx - width / 2) <= 70 && my >= y && my < y + 20;
                Gfx.round(width / 2 - 70, y, 140, 20, 5, hover ? Gfx.accent() : 0xA0201C2E);
                Gfx.text(names[i], (width - Gfx.width(names[i])) / 2.0, y + 6, 0xFFFFFF);
            }
            Gfx.text(message, (width - Gfx.width(message)) / 2.0, height / 2 + 64, 0xFFFFFF);
            Gfx.text("UID: " + uid(), 12, height - 14, 0xAAAAAA);
        }

        @Override
        protected void mouseClicked(int mx, int my, int button) {
            for (int i = 0; i < tiles().length; i++) {
                int y = height / 2 - 60 + i * 24;
                if (Math.abs(mx - width / 2) <= 70 && my >= y && my < y + 20) {
                    sound(SoundEvents.BLOCK_NOTE_CHIME, 1.4F);
                    press(i);
                    return;
                }
            }
        }

        void press(int i) {
            if (configs) {
                if (i == 4) mc.displayGuiScreen(null);
                else message = config(i / 2 + 1, i % 2 == 0);
            } else if (i == 0) mc.displayGuiScreen(new GuiWorldSelection(this));
            else if (i == 1) mc.displayGuiScreen(new GuiMultiplayer(this));
            else if (i == 2) mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
            else if (i == 3) mc.displayGuiScreen(new PsMenu(true));
            else mc.shutdown();
        }
    }
}
