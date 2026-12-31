package dobry.visuals;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.*;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.*;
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
import org.lwjgl.input.Mouse;
import java.awt.Color;
import java.text.SimpleDateFormat;
import java.util.*;

@Mod(modid = "dobryvisuals", name = "DobryVisuals Recode", version = "1.0.2", clientSideOnly = true)
public class DobryVisuals {
    static final String[] NAMES = {"Watermark", "FPS/Ping", "Coords", "Speed", "Clock", "Armor",
        "TargetHUD", "Cooldowns", "Keys", "Potions", "ModuleList", "HitParticles", "Trail",
        "JumpCircle", "Fullbright", "AutoSprint", "Zoom", "Crosshair", "CPS", "Inventory",
        "BlockOutline", "LowHP"};
    static final boolean[] ON = new boolean[NAMES.length];
    // 0 watermark, 1 info, 2 potions, 3 armor, 4 target, 5 cooldowns, 6 keys, 7 list, 8 cps, 9 inventory
    static final double[][] POS = {{0, .02}, {0, .14}, {0, .45}, {0, .85}, {.68, .68},
        {.28, .65}, {1, .95}, {1, 0}, {1, .5}, {.5, .72}};
    static final int[][] BOX = new int[10][4];
    static int rgb = 0xAA55FF;
    static boolean rainbow = false;
    static Configuration cfg;

    final KeyBinding key = new KeyBinding("DobryVisuals Recode menu", Keyboard.KEY_RSHIFT, "DobryVisuals");
    final List<String> info = new ArrayList<>(), modules = new ArrayList<>();
    final List<Long> clicks = new ArrayList<>();
    EntityLivingBase target;
    long targetTime, charkaEnd, gappleEnd, pearlEnd, chorusEnd;
    int drag = -1, dragX, dragY;
    boolean wasDown;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        cfg = new Configuration(e.getSuggestedConfigurationFile());
        for (int i = 0; i < ON.length; i++) ON[i] = cfg.get("on", "m" + i, i != 19).getBoolean();
        for (int i = 0; i < POS.length; i++) {
            POS[i][0] = cfg.get("pos", "x" + i, POS[i][0]).getDouble();
            POS[i][1] = cfg.get("pos", "y" + i, POS[i][1]).getDouble();
        }
        rgb = cfg.get("color", "rgb", rgb).getInt();
        rainbow = cfg.get("color", "rainbow", false).getBoolean();
        cfg.save();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(key);
        MinecraftForge.EVENT_BUS.register(this);
    }

    static int color() {
        return rainbow ? Color.HSBtoRGB(System.currentTimeMillis() % 4000 / 4000F, .6F, 1) & 0xFFFFFF : rgb;
    }

    static int accent() { return 0xFF000000 | color(); }

    static void panel(int x, int y, int w, int h) {
        Gui.drawRect(x, y, x + w, y + h, 0x90000000);
        Gui.drawRect(x, y, x + 1, y + h, accent());
    }

    static void text(String s, int x, int y, int c) {
        Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(s, x, y, c);
    }

    static int tw(String s) { return Minecraft.getMinecraft().fontRenderer.getStringWidth(s); }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (key.isPressed()) Minecraft.getMinecraft().displayGuiScreen(new Menu());
    }

    @SubscribeEvent
    public void onClick(MouseEvent e) {
        if (e.getButton() == 0 && e.isButtonstate()) clicks.add(System.currentTimeMillis());
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.player == null || mc.world == null) return;
        if (ON[14] && mc.gameSettings.gammaSetting < 100F) mc.gameSettings.gammaSetting = 100F;
        if (ON[15] && mc.player.movementInput.moveForward >= .8F && !mc.player.isSneaking()
                && !mc.player.collidedHorizontally && !mc.player.isHandActive()
                && mc.player.getFoodStats().getFoodLevel() > 6)
            mc.player.setSprinting(true);

        double dx = mc.player.posX - mc.player.prevPosX, dz = mc.player.posZ - mc.player.prevPosZ;
        if (ON[12] && dx * dx + dz * dz > .001 && !mc.isGamePaused())
            mc.world.spawnParticle(EnumParticleTypes.END_ROD, mc.player.posX - dx * 2,
                mc.player.posY + .1, mc.player.posZ - dz * 2, 0, .01, 0);

        info.clear();
        if (ON[1]) {
            NetworkPlayerInfo p = mc.getConnection() == null ? null
                : mc.getConnection().getPlayerInfo(mc.player.getUniqueID());
            info.add("FPS §f" + Minecraft.getDebugFPS() + (p == null ? "" : " §rPing §f" + p.getResponseTime()));
        }
        if (ON[2]) info.add("XYZ §f" + (int) Math.floor(mc.player.posX) + " "
            + (int) Math.floor(mc.player.posY) + " " + (int) Math.floor(mc.player.posZ));
        if (ON[3]) info.add("BPS §f" + String.format("%.1f", Math.sqrt(dx * dx + dz * dz) * 20));
        if (ON[4]) info.add("Time §f" + new SimpleDateFormat("HH:mm").format(new Date()));

        modules.clear();
        for (int i = 11; i < NAMES.length; i++) if (ON[i]) modules.add(NAMES[i]);
        modules.sort((a, b) -> tw(b) - tw(a));
    }

    // Ставит блок на экран и запоминает его рамку для перетаскивания
    static int[] place(int id, int w, int h, ScaledResolution r) {
        int[] b = BOX[id];
        b[0] = (int) (POS[id][0] * Math.max(0, r.getScaledWidth() - w));
        b[1] = (int) (POS[id][1] * Math.max(0, r.getScaledHeight() - h));
        b[2] = w;
        b[3] = h;
        return b;
    }

    static void lines(int id, List<String> list, ScaledResolution r) {
        if (list.isEmpty()) return;
        int w = 0;
        for (String s : list) w = Math.max(w, tw(s) + 9);
        int[] b = place(id, w, list.size() * 10 + 4, r);
        panel(b[0], b[1], b[2], b[3]);
        for (int i = 0; i < list.size(); i++) text(list.get(i), b[0] + 5, b[1] + 3 + i * 10, accent());
    }

    static void item(Minecraft mc, ItemStack s, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(s, x, y);
        RenderHelper.disableStandardItemLighting();
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.player == null
                || mc.gameSettings.showDebugInfo) return;
        ScaledResolution r = e.getResolution();
        boolean edit = mc.currentScreen instanceof GuiChat;
        long now = System.currentTimeMillis();
        for (int[] b : BOX) b[2] = 0;

        if (ON[0]) lines(0, Collections.singletonList(
            "DobryVisuals §7Recode §f" + mc.getSession().getUsername()), r);
        lines(1, info, r);

        if (ON[9]) {
            List<String> list = new ArrayList<>();
            for (PotionEffect p : mc.player.getActivePotionEffects())
                list.add(I18n.format(p.getEffectName()) + " " + (p.getAmplifier() + 1)
                    + " §7" + Potion.getPotionDurationString(p, 1F));
            if (edit && list.isEmpty()) list.add("Potions");
            lines(2, list, r);
        }

        if (ON[5]) {
            List<ItemStack> items = new ArrayList<>();
            for (int i = 3; i >= 0; i--) items.add(mc.player.inventory.armorInventory.get(i));
            items.add(mc.player.getHeldItemMainhand());
            items.removeIf(ItemStack::isEmpty);
            if (!items.isEmpty() || edit) {
                int[] b = place(3, Math.max(1, items.size()) * 26 + 4, 29, r);
                panel(b[0], b[1], b[2], b[3]);
                int x = b[0] + 7;
                for (ItemStack s : items) {
                    item(mc, s, x, b[1] + 2);
                    if (s.isItemStackDamageable()) {
                        int left = s.getMaxDamage() - s.getItemDamage();
                        float part = (float) left / s.getMaxDamage();
                        String n = String.valueOf(left);
                        text(n, x + 8 - tw(n) / 2, b[1] + 19,
                            part > .5F ? 0x55FF55 : part > .2F ? 0xFFFF55 : 0xFF5555);
                    }
                    x += 26;
                }
            }
        }

        if (ON[6]) {
            EntityLivingBase t = target != null && now - targetTime < 5000 && target.world == mc.world
                ? target : edit ? mc.player : null;
            if (t != null) {
                int[] b = place(4, 120, 36, r);
                int x = b[0], y = b[1];
                panel(x, y, 120, 36);
                if (t instanceof AbstractClientPlayer) {
                    mc.getTextureManager().bindTexture(((AbstractClientPlayer) t).getLocationSkin());
                    GlStateManager.color(1, 1, 1, 1);
                    Gui.drawScaledCustomSizeModalRect(x + 4, y + 4, 8, 8, 8, 8, 28, 28, 64, 64);
                    Gui.drawScaledCustomSizeModalRect(x + 4, y + 4, 40, 8, 8, 8, 28, 28, 64, 64);
                }
                float part = Math.min(1, Math.max(0, t.getHealth() / t.getMaxHealth()));
                text(mc.fontRenderer.trimStringToWidth(t.getName(), 80), x + 36, y + 5, 0xFFFFFF);
                text(String.format("%.1f HP", t.getHealth() + t.getAbsorptionAmount()), x + 36, y + 16, accent());
                Gui.drawRect(x + 36, y + 28, x + 115, y + 31, 0x60FFFFFF);
                Gui.drawRect(x + 36, y + 28, x + 36 + (int) (79 * part), y + 31, accent());
            }
        }

        if (ON[7]) {
            long[] ends = {charkaEnd, gappleEnd, pearlEnd, chorusEnd};
            String[] names = {"Charka", "Gapple", "Pearl", "Chorus"};
            List<String> list = new ArrayList<>();
            for (int i = 0; i < 4; i++)
                if (ends[i] > now) list.add(names[i] + " §f" + ((ends[i] - now + 999) / 1000) + "s");
            if (edit && list.isEmpty()) list.add("Cooldowns");
            lines(5, list, r);
        }

        if (ON[8]) {
            int[] b = place(6, 56, 56, r);
            keyBox("W", mc.gameSettings.keyBindForward, b[0] + 19, b[1], 18);
            keyBox("A", mc.gameSettings.keyBindLeft, b[0], b[1] + 19, 18);
            keyBox("S", mc.gameSettings.keyBindBack, b[0] + 19, b[1] + 19, 18);
            keyBox("D", mc.gameSettings.keyBindRight, b[0] + 38, b[1] + 19, 18);
            keyBox("SPACE", mc.gameSettings.keyBindJump, b[0], b[1] + 38, 56);
        }

        if (ON[10] && !modules.isEmpty()) {
            int w = tw(modules.get(0)) + 6;
            int[] b = place(7, w, modules.size() * 10, r);
            boolean right = POS[7][0] > .5;
            for (int i = 0; i < modules.size(); i++) {
                String s = modules.get(i);
                int x = right ? b[0] + w - tw(s) - 6 : b[0], y = b[1] + i * 10;
                Gui.drawRect(x, y, x + tw(s) + 6, y + 10, 0x70000000);
                text(s, x + 3, y + 1, accent());
            }
        }

        if (ON[18]) {
            clicks.removeIf(c -> now - c > 1000);
            lines(8, Collections.singletonList("CPS §f" + clicks.size()), r);
        }

        if (ON[19]) {
            int[] b = place(9, 166, 58, r);
            panel(b[0], b[1], b[2], b[3]);
            for (int i = 9; i < 36; i++) {
                ItemStack s = mc.player.inventory.mainInventory.get(i);
                if (s.isEmpty()) continue;
                int x = b[0] + 3 + (i - 9) % 9 * 18, y = b[1] + 3 + (i - 9) / 9 * 18;
                item(mc, s, x, y);
                RenderHelper.enableGUIStandardItemLighting();
                mc.getRenderItem().renderItemOverlays(mc.fontRenderer, s, x, y);
                RenderHelper.disableStandardItemLighting();
            }
        }

        if (ON[21] && mc.player.getHealth() <= 6) {
            String s = "LOW HP";
            text(s, (r.getScaledWidth() - tw(s)) / 2, r.getScaledHeight() / 2 - 24, 0xFF4444);
        }
    }

    static void keyBox(String n, KeyBinding k, int x, int y, int w) {
        Gui.drawRect(x, y, x + w, y + 18, k.isKeyDown() ? 0xC0000000 | color() : 0x90000000);
        text(n, x + (w - tw(n)) / 2, y + 5, 0xFFFFFF);
    }

    @SubscribeEvent
    public void onChatDraw(GuiScreenEvent.DrawScreenEvent.Post e) {
        if (!(e.getGui() instanceof GuiChat)) return;
        int mx = e.getMouseX(), my = e.getMouseY();
        boolean down = Mouse.isButtonDown(0);
        if (down && !wasDown)
            for (int i = 0; i < BOX.length; i++) {
                int[] b = BOX[i];
                if (b[2] > 0 && mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) {
                    drag = i;
                    dragX = mx - b[0];
                    dragY = my - b[1];
                }
            }
        if (drag >= 0) {
            if (down) {
                POS[drag][0] = clamp((mx - dragX) / (double) Math.max(1, e.getGui().width - BOX[drag][2]));
                POS[drag][1] = clamp((my - dragY) / (double) Math.max(1, e.getGui().height - BOX[drag][3]));
            } else {
                cfg.get("pos", "x" + drag, 0D).set(POS[drag][0]);
                cfg.get("pos", "y" + drag, 0D).set(POS[drag][1]);
                cfg.save();
                drag = -1;
            }
        }
        wasDown = down;
    }

    static double clamp(double v) { return Math.max(0, Math.min(1, v)); }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        if (ON[16] && Minecraft.getMinecraft().currentScreen == null && Keyboard.isKeyDown(Keyboard.KEY_V))
            e.setFOV(e.getFOV() / 4);
    }

    @SubscribeEvent
    public void onCrosshair(RenderGameOverlayEvent.Pre e) {
        if (!ON[17] || e.getType() != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        e.setCanceled(true);
        int x = e.getResolution().getScaledWidth() / 2, y = e.getResolution().getScaledHeight() / 2;
        Gui.drawRect(x - 5, y, x - 1, y + 1, accent());
        Gui.drawRect(x + 2, y, x + 6, y + 1, accent());
        Gui.drawRect(x, y - 5, x + 1, y - 1, accent());
        Gui.drawRect(x, y + 2, x + 1, y + 6, accent());
    }

    @SubscribeEvent
    public void onOutline(DrawBlockHighlightEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!ON[20] || e.getTarget().typeOfHit != RayTraceResult.Type.BLOCK) return;
        e.setCanceled(true);
        BlockPos pos = e.getTarget().getBlockPos();
        IBlockState st = mc.world.getBlockState(pos);
        double t = e.getPartialTicks();
        AxisAlignedBB box = st.getSelectedBoundingBox(mc.world, pos).grow(.002).offset(
            -(e.getPlayer().lastTickPosX + (e.getPlayer().posX - e.getPlayer().lastTickPosX) * t),
            -(e.getPlayer().lastTickPosY + (e.getPlayer().posY - e.getPlayer().lastTickPosY) * t),
            -(e.getPlayer().lastTickPosZ + (e.getPlayer().posZ - e.getPlayer().lastTickPosZ) * t));
        int c = color();
        GlStateManager.enableBlend();
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        GlStateManager.glLineWidth(3F);
        RenderGlobal.drawSelectionBoundingBox(box, (c >> 16 & 255) / 255F,
            (c >> 8 & 255) / 255F, (c & 255) / 255F, 1F);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.getEntityPlayer() != mc.player || !(e.getTarget() instanceof EntityLivingBase)) return;
        target = (EntityLivingBase) e.getTarget();
        targetTime = System.currentTimeMillis();
        if (ON[11]) for (int i = 0; i < 10; i++)
            mc.world.spawnParticle(EnumParticleTypes.CRIT_MAGIC, target.posX + Math.random() - .5,
                target.posY + Math.random() * 1.8, target.posZ + Math.random() - .5, 0, .1, 0);
    }

    @SubscribeEvent
    public void onJump(LivingEvent.LivingJumpEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!ON[13] || e.getEntity() != mc.player) return;
        for (int i = 0; i < 24; i++) {
            double a = Math.PI * i / 12;
            mc.world.spawnParticle(EnumParticleTypes.END_ROD, mc.player.posX, mc.player.posY + .1,
                mc.player.posZ, Math.cos(a) * .15, 0, Math.sin(a) * .15);
        }
    }

    @SubscribeEvent
    public void onEat(LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() != Minecraft.getMinecraft().player) return;
        ItemStack s = e.getItem();
        long now = System.currentTimeMillis();
        if (s.getItem() == Items.GOLDEN_APPLE) {
            if (s.getMetadata() == 1) charkaEnd = now + 60000;
            else gappleEnd = now + 30000;
        }
        if (s.getItem() == Items.CHORUS_FRUIT) chorusEnd = now + 15000;
    }

    @SubscribeEvent
    public void onUse(PlayerInteractEvent.RightClickItem e) {
        long now = System.currentTimeMillis();
        if (e.getEntityPlayer() == Minecraft.getMinecraft().player
                && e.getItemStack().getItem() == Items.ENDER_PEARL && now > pearlEnd)
            pearlEnd = now + 15000;
    }

    static class Btn extends GuiButton {
        Btn(int id, int x, int y, String s) { super(id, x, y, 88, 16, s); }

        @Override
        public void drawButton(Minecraft mc, int mx, int my, float t) {
            boolean on = id < ON.length ? ON[id] : rainbow;
            Gui.drawRect(x, y, x + width, y + height, 0xA0000000);
            if (on) Gui.drawRect(x, y + height - 2, x + width, y + height, accent());
            text(displayString, x + (width - tw(displayString)) / 2, y + 4, on ? 0xFFFFFF : 0x777777);
        }
    }

    static class Menu extends GuiScreen {
        @Override
        public void initGui() {
            for (int i = 0; i < NAMES.length; i++)
                addButton(new Btn(i, width / 2 - 179 + i % 4 * 90, 20 + i / 4 * 18, NAMES[i]));
            addButton(new Btn(100, width / 2 + 91, 110, "Rainbow"));
        }

        @Override
        protected void actionPerformed(GuiButton b) {
            if (b.id == 100) {
                rainbow = !rainbow;
                cfg.get("color", "rainbow", false).set(rainbow);
            } else {
                ON[b.id] = !ON[b.id];
                if (b.id == 14 && !ON[14]) mc.gameSettings.gammaSetting = 1F;
                cfg.get("on", "m" + b.id, true).set(ON[b.id]);
            }
            cfg.save();
        }

        @Override
        public void drawScreen(int mx, int my, float t) {
            drawDefaultBackground();
            drawDefaultBackground();
            drawCenteredString(fontRenderer, "DobryVisuals §7Recode 1.0.2", width / 2, 6, accent());
            super.drawScreen(mx, my, t);
            int x = width / 2 - 100;
            for (int i = 0; i < 3; i++) {
                int y = 134 + i * 14, shift = 16 - i * 8;
                if (Mouse.isButtonDown(0) && mx >= x && mx <= x + 200 && my >= y && my < y + 12)
                    rgb = rgb & ~(255 << shift) | (int) ((mx - x) * 255 / 200) << shift;
                int v = rgb >> shift & 255;
                drawRect(x, y + 5, x + 200, y + 7, 0x60FFFFFF);
                drawRect(x, y + 5, x + v * 200 / 255, y + 7, 0xFF000000 | 255 << shift);
                drawRect(x + v * 200 / 255 - 2, y + 1, x + v * 200 / 255 + 2, y + 11, -1);
                drawString(fontRenderer, "RGB".substring(i, i + 1), x - 12, y + 2, -1);
            }
            drawRect(x + 210, 134, x + 248, 174, accent());
        }

        @Override
        public void onGuiClosed() {
            cfg.get("color", "rgb", 0).set(rgb);
            cfg.save();
        }

        @Override
        public boolean doesGuiPauseGame() { return false; }
    }
}
