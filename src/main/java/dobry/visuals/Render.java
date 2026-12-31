package dobry.visuals;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;

@Mod.EventBusSubscriber(modid = "dobryvisuals", value = Side.CLIENT)
public class Render {
    static double lerp(double a, double b, float t) { return a + (b - a) * t; }

    static int alpha(int a) { return a << 24 | Gfx.color(); }

    static BufferBuilder start(int mode) {
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(mode, DefaultVertexFormats.POSITION_COLOR);
        return b;
    }

    // Кольцо с градиентом: от нижнего края к верхнему
    static void band(double x, double z, double y1, double r1, int a1, double y2, double r2, int a2) {
        BufferBuilder b = start(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= 40; i++) {
            double a = Math.PI * i / 20, c = Math.cos(a), s = Math.sin(a);
            Gfx.vertex(b, x + c * r1, y1, z + s * r1, alpha(a1));
            Gfx.vertex(b, x + c * r2, y2, z + s * r2, alpha(a2));
        }
        Tessellator.getInstance().draw();
    }

    @SubscribeEvent
    public static void world(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.getRenderViewEntity();
        if (mc.player == null || view == null) return;
        float pt = e.getPartialTicks();
        double vx = lerp(view.lastTickPosX, view.posX, pt);
        double vy = lerp(view.lastTickPosY, view.posY, pt);
        double vz = lerp(view.lastTickPosZ, view.posZ, pt);
        long now = System.currentTimeMillis();

        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        Gfx.begin();
        GlStateManager.depthMask(false);

        if (DobryVisuals.on("ChinaHat") && mc.gameSettings.thirdPersonView != 0) {
            double x = lerp(mc.player.lastTickPosX, mc.player.posX, pt) - vx;
            double y = lerp(mc.player.lastTickPosY, mc.player.posY, pt) - vy
                + mc.player.height + (mc.player.isSneaking() ? -.05 : .05);
            double z = lerp(mc.player.lastTickPosZ, mc.player.posZ, pt) - vz;
            double r = DobryVisuals.m("ChinaHat").get(0), h = DobryVisuals.m("ChinaHat").get(1);
            band(x, z, y, r, 100, y + h, 0, 220);
            band(x, z, y, r, 255, y + .02, r, 255);
        }

        if (DobryVisuals.on("TargetRing") && DobryVisuals.target != null && DobryVisuals.target.isEntityAlive()
                && DobryVisuals.target.world == mc.world && now - DobryVisuals.targetTime < 5000) {
            Entity t = DobryVisuals.target;
            double x = lerp(t.lastTickPosX, t.posX, pt) - vx;
            double y = lerp(t.lastTickPosY, t.posY, pt) - vy;
            double z = lerp(t.lastTickPosZ, t.posZ, pt) - vz;
            double time = now / 350.0 * DobryVisuals.m("TargetRing").get(0);
            double top = y + (Math.sin(time) + 1) / 2 * t.height;
            double r = t.width * .9;
            band(x, z, top, r, 230, top - Math.cos(time) * .35, r, 0);
        }

        DobryVisuals.jumps.removeIf(j -> now - j[3] > 900);
        for (double[] j : DobryVisuals.jumps) {
            double p = (now - j[3]) / 900.0;
            double r = DobryVisuals.m("JumpCircle").get(0) * (1 - (1 - p) * (1 - p));
            int a = (int) (220 * (1 - p));
            double y = j[1] - vy + .03;
            band(j[0] - vx, j[2] - vz, y, r, a, y, r * .7, 0);
        }

        if (DobryVisuals.on("Trail") && DobryVisuals.trail.size() > 1) {
            BufferBuilder b = start(GL11.GL_TRIANGLE_STRIP);
            int i = 0, n = DobryVisuals.trail.size();
            for (Vec3d v : DobryVisuals.trail) {
                int a = 180 * i++ / n;
                Gfx.vertex(b, v.x - vx, v.y - vy + .05, v.z - vz, alpha(a));
                Gfx.vertex(b, v.x - vx, v.y - vy + 1.2, v.z - vz, alpha(a / 4));
            }
            Tessellator.getInstance().draw();
        }

        GlStateManager.depthMask(true);
        Gfx.end();
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public static void outline(DrawBlockHighlightEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (!DobryVisuals.on("BlockOutline") || e.getTarget().typeOfHit != RayTraceResult.Type.BLOCK) return;
        e.setCanceled(true);
        BlockPos pos = e.getTarget().getBlockPos();
        IBlockState state = mc.world.getBlockState(pos);
        float t = e.getPartialTicks();
        Entity p = e.getPlayer();
        AxisAlignedBB box = state.getSelectedBoundingBox(mc.world, pos).grow(.002).offset(
            -lerp(p.lastTickPosX, p.posX, t), -lerp(p.lastTickPosY, p.posY, t),
            -lerp(p.lastTickPosZ, p.posZ, t));
        int c = Gfx.color();
        Gfx.begin();
        GlStateManager.depthMask(false);
        GlStateManager.glLineWidth(DobryVisuals.m("BlockOutline").get(0));
        RenderGlobal.drawSelectionBoundingBox(box, (c >> 16 & 255) / 255F,
            (c >> 8 & 255) / 255F, (c & 255) / 255F, 1F);
        GlStateManager.depthMask(true);
        Gfx.end();
    }
}
