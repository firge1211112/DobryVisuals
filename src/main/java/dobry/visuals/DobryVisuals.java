package dobry.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.*;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import java.text.SimpleDateFormat;
import java.util.*;

@Mod(modid = "dobryvisuals", name = "DobryVisuals Recode", version = "1.0.1", clientSideOnly = true)
public class DobryVisuals {
    static final String[] NAMES = {"Watermark", "FPS и пинг", "Координаты", "Скорость", "Часы",
        "Броня", "TargetHUD", "Кулдауны", "Клавиши", "Эффекты",
        "Список функций", "Частицы удара", "След", "Круг прыжка", "Fullbright"};
    static final boolean[] ON = new boolean[NAMES.length];
    static final int[] COLORS = {0xAA55FF, 0x33CCFF, 0xFF4466, 0x44EE88, 0xFFAA22};
    static int theme = 0;
    static Configuration config;

    final KeyBinding key = new KeyBinding("DobryVisuals Recode menu", Keyboard.KEY_RSHIFT, "DobryVisuals");
    EntityLivingBase target;
    long targetTime, enchantedEnd, appleEnd, pearlEnd, chorusEnd;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        config = new Configuration(e.getSuggestedConfigurationFile());
        for (int i = 0; i < ON.length; i++)
            ON[i] = config.get("recode", "m" + i, i != 14).getBoolean();
        theme = Math.abs(config.get("recode", "theme", 0).getInt()) % COLORS.length;
        config.save();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(key);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (key.isPressed()) Minecraft.getMinecraft().displayGuiScreen(new Menu());
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getEntityPlayer() != mc.player || !(e.getTarget() instanceof EntityLivingBase)) return;
        target = (EntityLivingBase) e.getTarget();
        targetTime = System.currentTimeMillis();
        if (!ON[11]) return;
        for (int i = 0; i < 15; i++)
            mc.world.spawnParticle(i % 3 == 0 ? EnumParticleTypes.HEART : EnumParticleTypes.CRIT_MAGIC,
                target.posX + Math.random() - 0.5, target.posY + Math.random() * 1.8,
                target.posZ + Math.random() - 0.5, 0, 0.1, 0);
    }

    @SubscribeEvent
    public void onJump(LivingEvent.LivingJumpEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!ON[13] || e.getEntity() != mc.player) return;
        for (int i = 0; i < 36; i++) {
            double a = Math.PI * 2 * i / 36;
            mc.world.spawnParticle(EnumParticleTypes.END_ROD, mc.player.posX, mc.player.posY + 0.1,
                mc.player.posZ, Math.cos(a) * 0.15, 0, Math.sin(a) * 0.15);
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.player == null || mc.world == null) return;
        if (ON[14]) mc.gameSettings.gammaSetting = 100F;
        double dx = mc.player.posX - mc.player.prevPosX, dz = mc.player.posZ - mc.player.prevPosZ;
        if (ON[12] && dx * dx + dz * dz > 0.001 && !mc.isGamePaused())
            mc.world.spawnParticle(EnumParticleTypes.END_ROD, mc.player.posX - dx * 2,
                mc.player.posY + 0.1, mc.player.posZ - dz * 2, 0, 0.01, 0);
    }

    // Секунды кулдауна: поменяй под свой сервер
    @SubscribeEvent
    public void onEat(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() != Minecraft.getMinecraft().player) return;
        ItemStack s = e.getItem();
        long now = System.currentTimeMillis();
        if (s.getItem() == Items.GOLDEN_APPLE) {
            if (s.getMetadata() == 1) enchantedEnd = now + 60_000;
            else appleEnd = now + 30_000;
        }
        if (s.getItem() == Items.CHORUS_FRUIT) chorusEnd = now + 15_000;
    }

    @SubscribeEvent
    public void onUse(PlayerInteractEvent.RightClickItem e) {
        long now = System.currentTimeMillis();
        if (e.getEntityPlayer() == Minecraft.getMinecraft().player
                && e.getItemStack().getItem() == Items.ENDER_PEARL && now > pearlEnd)
            pearlEnd = now + 15_000;
    }

    static int accent() { return 0xFF000000 | COLORS[theme]; }

    static void panel(int x, int y, int w, int h) {
        Gui.drawRect(x + 1, y, x + w - 1, y + h, 0xB0101018);
        Gui.drawRect(x, y + 1, x + 1, y + h - 1, 0xB0101018);
        Gui.drawRect(x + w - 1, y + 1, x + w, y + h - 1, 0xB0101018);
        Gui.drawRect(x + 1, y, x + w - 1, y + 1, accent());
    }

    static void text(String s, int x, int y, int color) {
        Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(s, x, y, color);
    }

    static int textWidth(String s) {
        return Minecraft.getMinecraft().fontRenderer.getStringWidth(s);
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.player == null
                || mc.gameSettings.showDebugInfo) return;
        int w = e.getResolution().getScaledWidth(), h = e.getResolution().getScaledHeight();
        long now = System.currentTimeMillis();

        if (ON[0]) {
            String s = "DobryVisuals §7Recode §8| §f" + mc.getSession().getUsername();
            panel(4, 4, textWidth(s) + 10, 16);
            text(s, 9, 8, accent());
        }

        List<String> info = new ArrayList<>();
        if (ON[1]) {
            NetworkPlayerInfo p = mc.getConnection() == null ? null
                : mc.getConnection().getPlayerInfo(mc.player.getUniqueID());
            info.add("FPS §f" + Minecraft.getDebugFPS() + (p == null ? "" : "  §rPing §f" + p.getResponseTime()));
        }
        if (ON[2]) info.add("XYZ §f" + (int) Math.floor(mc.player.posX) + " "
            + (int) Math.floor(mc.player.posY) + " " + (int) Math.floor(mc.player.posZ));
        if (ON[3]) {
            double dx = mc.player.posX - mc.player.prevPosX, dz = mc.player.posZ - mc.player.prevPosZ;
            info.add("BPS §f" + String.format("%.1f", Math.sqrt(dx * dx + dz * dz) * 20));
        }
        if (ON[4]) info.add("Time §f" + new SimpleDateFormat("HH:mm").format(new Date()));
        int y = 23;
        if (!info.isEmpty()) {
            int pw = 80;
            for (String s : info) pw = Math.max(pw, textWidth(s) + 10);
            panel(4, y, pw, info.size() * 10 + 5);
            for (int i = 0; i < info.size(); i++) text(info.get(i), 9, y + 4 + i * 10, accent());
            y += info.size() * 10 + 9;
        }

        if (ON[9]) for (PotionEffect p : mc.player.getActivePotionEffects()) {
            String s = I18n.format(p.getEffectName()) + " " + (p.getAmplifier() + 1)
                + " §7" + Potion.getPotionDurationString(p, 1.0F);
            panel(4, y, textWidth(s) + 10, 13);
            text(s, 9, y + 3, accent());
            y += 15;
        }

        if (ON[5]) drawArmor(mc, h);
        if (ON[6]) drawTarget(mc, w, h, now);

        if (ON[7]) {
            long[] ends = {enchantedEnd, appleEnd, pearlEnd, chorusEnd};
            String[] names = {"Чарка", "Гэпл", "Перл", "Хорус"};
            int cy = h / 2 + 10;
            for (int i = 0; i < ends.length; i++) {
                if (ends[i] <= now) continue;
                panel(w / 2 - 110, cy, 80, 14);
                text(names[i] + " §f" + ((ends[i] - now + 999) / 1000) + "с", w / 2 - 105, cy + 3, accent());
                cy += 16;
            }
        }

        if (ON[8]) {
            int x = w - 62, ky = h - 82;
            keyBox("W", mc.gameSettings.keyBindForward, x + 20, ky, 18);
            keyBox("A", mc.gameSettings.keyBindLeft, x, ky + 20, 18);
            keyBox("S", mc.gameSettings.keyBindBack, x + 20, ky + 20, 18);
            keyBox("D", mc.gameSettings.keyBindRight, x + 40, ky + 20, 18);
            keyBox("SPACE", mc.gameSettings.keyBindJump, x, ky + 40, 58);
        }

        if (ON[10]) {
            List<String> list = new ArrayList<>();
            for (int i = 0; i < ON.length; i++) if (ON[i] && i != 0 && i != 10) list.add(NAMES[i]);
            list.sort((a, b) -> textWidth(b) - textWidth(a));
            int ly = 4;
            for (String s : list) {
                int tw = textWidth(s);
                Gui.drawRect(w - tw - 9, ly, w - 2, ly + 11, 0x90101018);
                Gui.drawRect(w - 2, ly, w, ly + 11, accent());
                text(s, w - tw - 6, ly + 2, accent());
                ly += 11;
            }
        }
    }

    static void keyBox(String name, KeyBinding k, int x, int y, int w) {
        boolean down = k.isKeyDown();
        Gui.drawRect(x, y, x + w, y + 18, down ? accent() : 0xB0101018);
        text(name, x + (w - textWidth(name)) / 2, y + 5, 0xFFFFFFFF);
    }

    static void drawArmor(Minecraft mc, int h) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 3; i >= 0; i--) items.add(mc.player.inventory.armorInventory.get(i));
        items.add(mc.player.getHeldItemMainhand());
        items.removeIf(ItemStack::isEmpty);
        if (items.isEmpty()) return;
        int y = h - 20 - items.size() * 17;
        panel(4, y - 3, 66, items.size() * 17 + 5);
        for (ItemStack s : items) {
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(s, 7, y);
            RenderHelper.disableStandardItemLighting();
            if (s.isItemStackDamageable()) {
                int left = s.getMaxDamage() - s.getItemDamage();
                float part = (float) left / s.getMaxDamage();
                int color = part > 0.5F ? 0x55FF55 : part > 0.2F ? 0xFFFF55 : 0xFF5555;
                text(String.valueOf(left), 27, y + 4, color);
            } else text("x" + s.getCount(), 27, y + 4, 0xFFFFFF);
            y += 17;
        }
    }

    void drawTarget(Minecraft mc, int w, int h, long now) {
        if (target == null || now - targetTime > 5000 || target.world != mc.world) return;
        int x = w / 2 + 20, y = h / 2 + 10;
        panel(x, y, 134, 40);
        if (target instanceof AbstractClientPlayer) {
            mc.getTextureManager().bindTexture(((AbstractClientPlayer) target).getLocationSkin());
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableBlend();
            Gui.drawScaledCustomSizeModalRect(x + 4, y + 4, 8, 8, 8, 8, 32, 32, 64, 64);
            Gui.drawScaledCustomSizeModalRect(x + 4, y + 4, 40, 8, 8, 8, 32, 32, 64, 64);
        } else {
            Gui.drawRect(x + 4, y + 4, x + 36, y + 36, 0xFF303040);
            text("MOB", x + 11, y + 16, 0xFFFFFF);
        }
        float hp = Math.max(0, target.getHealth());
        float part = Math.min(1, hp / target.getMaxHealth());
        text(mc.fontRenderer.trimStringToWidth(target.getName(), 90), x + 40, y + 6, 0xFFFFFF);
        text("HP " + String.format("%.1f", hp + target.getAbsorptionAmount()), x + 40, y + 18, accent());
        Gui.drawRect(x + 40, y + 30, x + 128, y + 34, 0xFF303040);
        Gui.drawRect(x + 40, y + 30, x + 40 + (int) (88 * part), y + 34, accent());
    }

    static class Btn extends GuiButton {
        Btn(int id, int x, int y, int w, String s) { super(id, x, y, w, 20, s); }

        @Override
        public void drawButton(Minecraft mc, int mx, int my, float ticks) {
            if (!visible) return;
            hovered = mx >= x && my >= y && mx < x + width && my < y + height;
            boolean on = id < ON.length && ON[id];
            panel(x, y, width, height);
            if (on || hovered) Gui.drawRect(x + 2, y + 2, x + width - 2, y + height - 2,
                (on ? 0x60000000 : 0x25000000) | COLORS[theme]);
            text(displayString, x + (width - textWidth(displayString)) / 2, y + 6, on ? 0xFFFFFF : 0x999999);
        }
    }

    static class Menu extends GuiScreen {
        @Override
        public void initGui() {
            for (int i = 0; i < NAMES.length; i++)
                addButton(new Btn(i, width / 2 - 168 + (i % 3) * 113, 45 + (i / 3) * 23, 109, NAMES[i]));
            addButton(new Btn(100, width / 2 - 55, 45 + 5 * 23 + 4, 109, "Сменить цвет"));
        }

        @Override
        protected void actionPerformed(GuiButton b) {
            if (b.id == 100) {
                theme = (theme + 1) % COLORS.length;
                config.get("recode", "theme", 0).set(theme);
            } else {
                ON[b.id] = !ON[b.id];
                if (b.id == 14 && !ON[14]) mc.gameSettings.gammaSetting = 1F;
                config.get("recode", "m" + b.id, true).set(ON[b.id]);
            }
            config.save();
        }

        @Override
        public void drawScreen(int mx, int my, float ticks) {
            drawDefaultBackground();
            drawCenteredString(fontRenderer, "DobryVisuals §7Recode 1.0.1", width / 2, 25, accent());
            super.drawScreen(mx, my, ticks);
        }

        @Override
        public boolean doesGuiPauseGame() { return false; }
    }
}
