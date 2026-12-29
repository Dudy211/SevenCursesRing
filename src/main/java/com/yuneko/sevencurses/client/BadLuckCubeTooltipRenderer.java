package com.yuneko.sevencurses.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.yuneko.sevencurses.badluck.CubeFaces;
import com.yuneko.sevencurses.item.SevenCursesItems;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RenderTooltipEvent;
import org.joml.Matrix4f;

/**
 * 非洲立方的自绘悬浮框：一个缓缓旋转的立方体 + 实时显示「对外那一面」的标签。
 * 按住 Shift 改为罗列全部 12 条诅咒。
 */
public final class BadLuckCubeTooltipRenderer {

    /** 64x48 展开图（4x3 格，每格 16x16）。 */
    private static final ResourceLocation TEX =
            new ResourceLocation("sevencurses", "textures/gui/bad_luck_cube_faces.png");

    /** {ox,oy,oz, ux,uy,uz, vx,vy,vz, nx,ny,nz, cellU,cellV} —— 顺序同 CubeFaces.FACES。 */
    private static final double[][] FACES = {
            {-1, 1, -1,  2, 0, 0,  0, 0, 2,   0, 1, 0,   16, 0},    // 0 空 top
            {-1, 1, -1,  0, 0, 2,  0, -2, 0, -1, 0, 0,    0, 16},   // 1 贪 left
            {-1, 1, 1,   2, 0, 0,  0, -2, 0,  0, 0, 1,   16, 16},   // 2 危 front
            {1, 1, 1,    0, 0, -2, 0, -2, 0,  1, 0, 0,   32, 16},   // 3 衰 right
            {1, 1, -1,  -2, 0, 0,  0, -2, 0,  0, 0, -1,  48, 16},   // 4 耗 back
            {-1, -1, 1,  2, 0, 0,  0, 0, -2,  0, -1, 0,  16, 32},   // 5 漏 bottom
    };

    private static final double CUBE_SCALE = 23.0D;
    private static final double Y_STRETCH = 1.16D;
    private static final double PERSPECTIVE = 8.0D;

    /** 标签闪烁用：上一次最朝外的面 + 切换时刻。 */
    private static int lastBest = -1;
    private static long lastBestAt = 0L;

    private BadLuckCubeTooltipRenderer() {
    }

    public static void onPre(RenderTooltipEvent.Pre event) {
        if (!event.getItemStack().is(SevenCursesItems.BAD_LUCK_CUBE.get())) return;
        Font font = event.getFont();
        GuiGraphics g = event.getGraphics();
        boolean all = Screen.hasShiftDown();

        String title = event.getItemStack().getHoverName().getString();
        String hint = Component.translatable(all ? "sevencurses.cube.hint.back" : "sevencurses.cube.hint").getString();

        int W;
        int H;
        if (all) {
            int maxW = 0;
            for (CubeFaces.Face f : CubeFaces.FACES) {
                maxW = Math.max(maxW, faceLineWidth(font, f));
            }
            W = Math.min(380, Math.max(220, maxW + 20));
            H = 30 + CubeFaces.FACES.length * 12 + 18;
        } else {
            W = 208;
            H = 200;
        }

        float scale = Math.min(1f, Math.min((event.getScreenWidth() - 8f) / W, (event.getScreenHeight() - 8f) / H));
        if (scale <= 0f) return;
        int pw = (int) Math.ceil(W * scale);
        int ph = (int) Math.ceil(H * scale);
        int x = event.getX() + 12;
        if (x + pw > event.getScreenWidth() - 4) x = event.getX() - pw - 8;
        x = Math.max(4, Math.min(x, event.getScreenWidth() - pw - 4));
        int y = Math.max(4, Math.min(event.getY() - 12, event.getScreenHeight() - ph - 4));
        event.setCanceled(true);

        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 400);
            pose.scale(scale, scale, 1);
            g.fill(-1, -1, W + 1, H + 1, 0xFF8C623D);
            g.fillGradient(0, 0, W, H, 0xFF272029, 0xFF100E16);
            centered(g, font, title, W / 2f, 7, 0xFFF5E7B8, 1f);
            g.fill(14, 20, W - 14, 21, 0xFF63503A);
            if (all) {
                drawAll(g, font, W, hint);
            } else {
                drawCubeMode(g, font, W, hint);
            }
        } finally {
            pose.popPose();
        }
    }

    /* ---------------- 普通模式：旋转立方体 + 对外面露出的标签 ---------------- */

    private static void drawCubeMode(GuiGraphics g, Font font, int W, String hint) {
        int cx = W / 2;
        int cy = 84;
        long t = System.currentTimeMillis();
        double theta = (t % 26000L) / 26000.0D * Math.PI * 2.0D;
        // 绕 Y 匀速转 + 俯仰缓慢摆动（负角度时会翻到下面 → 底面也能看到）
        double yaw = theta;
        double pitch = 0.60D * Math.sin(theta);
        double cp = Math.cos(pitch), sp = Math.sin(pitch);
        double cyw = Math.cos(yaw), syw = Math.sin(yaw);

        int[] order = new int[6];
        int visible = 0;
        double[] nz = new double[6];
        double[] depth = new double[6];
        int best = -1;
        double bestZ = 0.0D;
        for (int i = 0; i < 6; i++) {
            double[] f = FACES[i];
            double[] n = rot(f[9], f[10], f[11], cyw, syw, cp, sp);
            if (n[2] <= 0.0D) continue;
            nz[i] = n[2];
            double[] c = rot(f[0] + f[3] / 2 + f[6] / 2, f[1] + f[4] / 2 + f[7] / 2, f[2] + f[5] / 2 + f[8] / 2,
                    cyw, syw, cp, sp);
            depth[i] = c[2];
            order[visible++] = i;
            if (n[2] > bestZ) {
                bestZ = n[2];
                best = i;
            }
        }
        // 远的先画
        for (int a = 0; a < visible; a++) {
            for (int b = a + 1; b < visible; b++) {
                if (depth[order[b]] < depth[order[a]]) {
                    int tmp = order[a];
                    order[a] = order[b];
                    order[b] = tmp;
                }
            }
        }
        // ---- 厄运气场：脉动光环 + 两条缠绕的暗紫飘带（都画在立方体后面）----
        long now = t;
        double pulse = 0.5D + 0.5D * Math.sin(now / 700.0D);
        for (int ring = 0; ring < 2; ring++) {
            int r = (int) (34 + ring * 12 + pulse * 3);
            int alpha = (int) ((ring == 0 ? 0.16D : 0.08D) * (0.6D + 0.4D * pulse) * 255);
            int col = (alpha << 24) | 0x5A2E6B;
            for (int dy = -r; dy <= r; dy += 3) {
                int half = r - Math.abs(dy);
                g.fill(cx - half, cy + dy, cx + half, cy + dy + 3, col);
            }
        }
        for (int band = 0; band < 2; band++) {
            for (int j = 0; j < 26; j++) {
                double u = j / 26.0D;
                double ang = now * 0.0009D * (band == 0 ? 1 : -1) + band * Math.PI + u * Math.PI * 2.2D;
                double rx = 44 + 4 * Math.sin(u * 6.5D + now * 0.0017D);
                double ry = 26 + 3 * Math.cos(u * 5.0D + now * 0.0013D);
                int px = (int) (cx + Math.cos(ang) * rx);
                int py = (int) (cy + Math.sin(ang) * ry - 8);
                int a = (int) (Math.sin(Math.PI * u) * 150);
                g.fill(px, py, px + 2, py + 2, (a << 24) | 0x9B6BD4);
            }
        }
        var pose = g.pose();
        for (int k = 0; k < visible; k++) {
            int i = order[k];
            double[] f = FACES[i];
            double[] p00 = project(f[0], f[1], f[2], cx, cy, cyw, syw, cp, sp);
            double[] p10 = project(f[0] + f[3], f[1] + f[4], f[2] + f[5], cx, cy, cyw, syw, cp, sp);
            double[] p01 = project(f[0] + f[6], f[1] + f[7], f[2] + f[8], cx, cy, cyw, syw, cp, sp);
            double dux = (p10[0] - p00[0]) / 16.0D, duy = (p10[1] - p00[1]) / 16.0D;
            double dvx = (p01[0] - p00[0]) / 16.0D, dvy = (p01[1] - p00[1]) / 16.0D;
            pose.pushPose();
            pose.translate(p00[0], p00[1], 0);
            pose.mulPoseMatrix(new Matrix4f().set(new float[]{
                    (float) dux, (float) duy, 0f, 0f,
                    (float) dvx, (float) dvy, 0f, 0f,
                    0f, 0f, 1f, 0f,
                    0f, 0f, 0f, 1f}));
            float br = (float) ((0.70D + 0.30D * nz[i]) * (0.90D + 0.10D * Math.sin(now * 0.011D)));
            RenderSystem.setShaderColor(br, br, br, 1f);
            g.blit(TEX, 0, 0, (int) f[12], (int) f[13], 16, 16, 64, 48);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            pose.popPose();
        }

        // ---- 立方体前面：缓缓上升的厄运烟点 ----
        for (int i = 0; i < 7; i++) {
            long per = 3200 + i * 430L;
            double ph = ((now + i * 733L) % per) / (double) per;
            int mx = (int) (cx + Math.sin(i * 1.7D + now * 0.0011D) * 30 + (i - 3) * 4);
            int my = (int) (cy + 42 - ph * 78);
            int a = (int) ((1.0D - ph) * (1.0D - ph) * 190);
            int sz = 2 + (int) (ph * 2);
            g.fill(mx, my, mx + sz, my + sz, (a << 24) | 0xB98BE0);
        }

        if (best >= 0) {
            if (best != lastBest) {
                lastBest = best;
                lastBestAt = now;
            }
            boolean flash = now - lastBestAt < 500L;
            CubeFaces.Face face = CubeFaces.FACES[best];
            centered(g, font, Component.translatable(face.nameKey()).getString(), W / 2f, 142,
                    0xFF000000 | face.color(), flash ? 1.32f : 1.15f);
            CubeFaces.Curse[] cs = face.curses();
            for (int i = 0; i < cs.length; i++) {
                centered(g, font, "· " + curseLine(cs[i]), W / 2f, 156 + i * 11, 0xFFCEC2B3, 0.95f);
            }
        }
        centered(g, font, hint, W / 2f, 181, 0xFFB2A498, 0.85f);
    }

    /* ---------------- Shift：罗列全部诅咒 ---------------- */

    private static void drawAll(GuiGraphics g, Font font, int W, String hint) {
        int y = 28;
        for (CubeFaces.Face face : CubeFaces.FACES) {
            String name = Component.translatable(face.nameKey()).getString();
            g.drawString(font, name, 8, y, 0xFF000000 | face.color(), false);
            StringBuilder rest = new StringBuilder();
            CubeFaces.Curse[] cs = face.curses();
            for (int i = 0; i < cs.length; i++) {
                if (i > 0) rest.append(" · ");
                rest.append(curseLine(cs[i]));
            }
            g.drawString(font, rest.toString(), 8 + Math.max(18, font.width(name) + 8), y, 0xFFCEC2B3, false);
            y += 12;
        }
        centered(g, font, hint, W / 2f, y + 4, 0xFFB2A498, 0.85f);
    }

    /* ---------------- helpers ---------------- */

    private static String curseLine(CubeFaces.Curse c) {
        String n = Component.translatable(c.nameKey()).getString();
        String ch = c.chance() != null ? c.chance() : Component.translatable("sevencurses.cube.always").getString();
        return n + " " + ch;
    }

    private static int faceLineWidth(Font font, CubeFaces.Face face) {
        int w = Math.max(18, font.width(Component.translatable(face.nameKey()).getString()) + 8);
        CubeFaces.Curse[] cs = face.curses();
        for (int i = 0; i < cs.length; i++) {
            if (i > 0) w += font.width(" · ");
            w += font.width(curseLine(cs[i]));
        }
        return w;
    }

    private static double[] rot(double x, double y, double z, double cyw, double syw, double cp, double sp) {
        double x1 = x * cyw + z * syw;
        double z1 = -x * syw + z * cyw;
        double y2 = y * cp - z1 * sp;
        double z2 = y * sp + z1 * cp;
        return new double[]{x1, y2, z2};
    }

    private static double[] project(double x, double y, double z, int cx, int cy,
                                    double cyw, double syw, double cp, double sp) {
        double[] r = rot(x, y, z, cyw, syw, cp, sp);
        double persp = PERSPECTIVE / (PERSPECTIVE - r[2]);
        return new double[]{cx + r[0] * CUBE_SCALE * persp,
                cy - r[1] * CUBE_SCALE * persp * Y_STRETCH, r[2]};
    }

    private static void centered(GuiGraphics g, Font f, String s, float x, float y, int color, float scale) {
        var p = g.pose();
        p.pushPose();
        p.translate(x, y, 0);
        p.scale(scale, scale, 1);
        g.drawString(f, s, -f.width(s) / 2, 0, color, false);
        p.popPose();
    }
}
