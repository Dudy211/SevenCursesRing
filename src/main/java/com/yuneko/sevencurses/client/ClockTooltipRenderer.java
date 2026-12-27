package com.yuneko.sevencurses.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import com.yuneko.sevencurses.item.SevenCursesItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RenderTooltipEvent;
import org.lwjgl.glfw.GLFW;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Native GUI port of the HTML dial; cosmetic only. */
public final class ClockTooltipRenderer {
    private static final ResourceLocation DIAL = new ResourceLocation("sevencurses", "textures/gui/clock_dial.png");
    private static final int GOLD = 0xFFE3B866, PALE = 0xFFF5E7B8, RED = 0xFFD16A6C;
    private static final int SIZE = 192;
    private record Rune(String glyph, String name, String text) {}
    private static final Rune[][] RUNES = loadRunes();

    private ClockTooltipRenderer() {}

    private static Rune[][] loadRunes() {
        try (var reader = new InputStreamReader(ClockTooltipRenderer.class.getResourceAsStream(
                "/assets/sevencurses/clock/runes.json"), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, Rune[][].class);
        } catch (Exception e) {
            com.yuneko.sevencurses.SevenCursesMod.LOG.error("Unable to read clock rune data", e);
            return null;
        }
    }

    public static void onPre(RenderTooltipEvent.Pre event) {
        if (RUNES == null || !event.getItemStack().is(SevenCursesItems.CLOCK_CURSE.get())) return;
        Minecraft mc = Minecraft.getInstance();
        double tick = mc.level == null ? 6000.0 : Math.floorMod(mc.level.getDayTime(), 24000L) + mc.getFrameTime();
        double shifted = tick + 6000.0;
        int hour = ((int)((shifted + 500) / 1000)) % 24;
        int minute = ((int)((shifted * 60 + 500) / 1000)) % 60;
        long win = mc.getWindow().getWindow();
        int mode = Screen.hasShiftDown() ? 0 : InputConstants.isKeyDown(win, GLFW.GLFW_KEY_LEFT_ALT)
                || InputConstants.isKeyDown(win, GLFW.GLFW_KEY_RIGHT_ALT) ? 1 : -1;
        GuiGraphics g = event.getGraphics();
        Font font = event.getFont();
        int width = 216, height = 264, cols = 1;
        if (mode >= 0) {
            cols = mode == 0 ? 2 : 3;
            if (event.getScreenWidth() < 380) cols = 2;
            height = 33 + ((RUNES[mode].length + cols - 1) / cols) * 22;
            width = Math.min(495, Math.max(216, event.getScreenWidth() - 10));
        }
        float scale = Math.min(1f, Math.min((event.getScreenWidth()-8f)/width, (event.getScreenHeight()-8f)/height));
        if (scale <= 0) return;
        int pw = (int)Math.ceil(width*scale), ph = (int)Math.ceil(height*scale);
        int x = event.getX() + 12;
        if (x + pw > event.getScreenWidth()-4) x = event.getX()-pw-8;
        x = Math.max(4, Math.min(x, event.getScreenWidth()-pw-4));
        int y = Math.max(4, Math.min(event.getY()-12, event.getScreenHeight()-ph-4));
        event.setCanceled(true);
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x,y,400);
            pose.scale(scale,scale,1);
            g.fill(-1,-1,width+1,height+1,0xFF8C623D);
            g.fillGradient(0,0,width,height,0xFF272029,0xFF100E16);
            centered(g,font,event.getItemStack().getHoverName().getString(),width/2,7,PALE,1f);
            g.fill(14,20,width-14,21,0xFF63503A);
            if (mode < 0) {
                int cx=width/2, cy=121;
                g.blit(DIAL,cx-SIZE/2,cy-SIZE/2,0,0,SIZE,SIZE,SIZE,SIZE);
                drawDial(g,font,cx,cy,shifted,hour,minute);
                int seconds=(int)(shifted*3600/1000);
                centered(g,font,String.format(Locale.ROOT,"%02d:%02d:%02d",seconds/3600%24,seconds/60%60,seconds%60),cx,221,PALE,1f);
                centered(g,font,RUNES[0][hour].glyph+" · "+RUNES[0][hour].name+"  /  "+RUNES[1][minute].glyph+" · "+RUNES[1][minute].name,cx,234,GOLD,.9f);
                centered(g,font,Component.translatable("sevencurses.clock.hint").getString(),cx,247,0xFFB2A498,.85f);
            } else {
                int rows=(RUNES[mode].length+cols-1)/cols, colWidth=(width-10)/cols;
                for (int i=0;i<RUNES[mode].length;i++) {
                    Rune r=RUNES[mode][i];
                    int rx=7+i/rows*colWidth, ry=26+i%rows*22;
                    boolean active=i==(mode==0?hour:minute);
                    g.drawString(font,String.format(Locale.ROOT,"%02d · %s %s",i,r.glyph,r.name),rx,ry,active?PALE:GOLD,false);
                    float ts=Math.min(.86f,(colWidth-6f)/Math.max(1,font.width(r.text)));
                    pose.pushPose();
                    pose.translate(rx,ry+10,0);
                    pose.scale(ts,ts,1);
                    g.drawString(font,r.text,0,0,0xFFCEC2B3,false);
                    pose.popPose();
                }
            }
        } finally { pose.popPose(); }
    }

    private static void drawDial(GuiGraphics g, Font font,int cx,int cy,double shifted,int hour,int minute) {
        for (int i=0;i<12;i++) {
            double angle=i*30;
            int h=displayedHour(i,shifted);
            glyph(g,font,Integer.toString(i==0?12:i),cx,cy,79,angle,0xFFCFBE9F,.85f);
            glyph(g,font,RUNES[0][h].glyph,cx,cy,49,angle,h==hour?PALE:0xFFB6945F,.95f);
        }
        for(int i=0;i<60;i++) glyph(g,font,RUNES[1][i].glyph,cx,cy,71,i*6,i==minute?PALE:0xFFAAA092,.62f);
        hand(g,cx,cy,81,shifted*21.6,1,RED);
        hand(g,cx,cy,71,shifted*.36,3,GOLD);
        hand(g,cx,cy,49,shifted*.03,5,PALE);
        g.fill(cx-3,cy-3,cx+4,cy+4,0xFF3D2E2B);
        g.fill(cx-2,cy-2,cx+3,cy+3,GOLD);
    }

    static int displayedHour(int slot,double shifted) {
        return Math.floorMod((int)(slot+12*(Math.floor((shifted-slot*1000-500)/12000.0)+1)),24);
    }

    private static void glyph(GuiGraphics g,Font f,String s,int cx,int cy,int radius,double angle,int color,float scale) {
        double a=Math.toRadians(angle-90);
        centered(g,f,s,(float)(cx+radius*Math.cos(a)),(float)(cy+radius*Math.sin(a)-f.lineHeight*scale/2),color,scale);
    }
    private static void centered(GuiGraphics g,Font f,String s,float x,float y,int color,float scale) {
        var p=g.pose();p.pushPose();p.translate(x,y,0);p.scale(scale,scale,1);
        g.drawString(f,s,-f.width(s)/2,0,color,false);p.popPose();
    }
    private static void hand(GuiGraphics g,int x,int y,int length,double angle,int width,int color) {
        var p=g.pose();p.pushPose();p.translate(x,y,0);
        p.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float)(angle%360-90)));
        // 针根略向后伸，针身中心对齐，针尖收成一点；不同针有明显的长度/厚度层级。
        int tail=Math.max(3,width+2);
        g.fill(-tail,-width/2, length-3, (width+1)/2, color);
        g.fill(length-4,-Math.max(1,width/2-1),length+1,Math.max(1,width/2),color);
        p.popPose();
    }
}
