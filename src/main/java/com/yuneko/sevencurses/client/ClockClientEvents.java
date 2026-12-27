package com.yuneko.sevencurses.client;

import com.yuneko.sevencurses.clock.ClockRunes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.sound.PlaySoundEvent;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;

/** 时刻钟里只能看客户端的分符：28 暗侵 / 29 光弱 / 41 哑声 / 55 重身。 */
public final class ClockClientEvents {

    private static final String[] INTERACT_SUFFIX = {
            ".step", ".hit", ".place", ".break", ".fall", ".open", ".close", ".click", ".dig"};

    /** 我们改 gamma 前的原值；<0 = 当前没在托管。 */
    private static double savedGamma = -1.0D;
    /** 55 重身：这次下落是否已经加速过（每次起跳只生效一次）。 */
    private static boolean fallBoosted = false;

    private ClockClientEvents() {
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.options == null) return;
        if (mc.player == null || mc.level == null) {
            restoreGamma(mc);
            fallBoosted = false;
            return;
        }
        Player p = mc.player;
        boolean worn = ClockRunes.worn(p);
        int m = worn ? ClockRunes.minuteIndex(mc.level.getDayTime()) : -1;

        // 55 重身：跳跃后刚开始下落时，一次把下落速度 +3%
        if (m == 55) {
            if (p.onGround()) {
                fallBoosted = false;
            } else if (!fallBoosted && p.getDeltaMovement().y < 0.0D) {
                Vec3 v = p.getDeltaMovement();
                p.setDeltaMovement(v.x, v.y * 1.03D, v.z);
                fallBoosted = true;
            }
        } else {
            fallBoosted = false;
        }

        // 28 暗侵（黑暗里可视距离 −5%）/ 29 光弱（明亮处发光 −5%）→ 压 gamma
        double factor = 1.0D;
        if (worn) {
            int light = mc.level.getMaxLocalRawBrightness(p.blockPosition());
            if (m == 28 && light <= 7) factor = 0.80D;
            else if (m == 29 && light >= 8) factor = 0.80D;
        }
        if (factor < 1.0D) {
            if (savedGamma < 0.0D) savedGamma = mc.options.gamma().get();
            mc.options.gamma().set(savedGamma * factor);
        } else {
            restoreGamma(mc);
        }
    }

    private static void restoreGamma(Minecraft mc) {
        if (savedGamma >= 0.0D) {
            mc.options.gamma().set(savedGamma);
            savedGamma = -1.0D;
        }
    }

    /** 41 哑声：脚步 / 交互类音效的响度 −5%（等价于可听半径 −5%）。 */
    public static void onPlaySound(PlaySoundEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null) return;
        SoundInstance s = e.getSound();
        if (s == null) return;
        if (!ClockRunes.worn(mc.player)) return;
        if (ClockRunes.minuteIndex(mc.level.getDayTime()) != 41) return;
        String path = s.getLocation().getPath();
        boolean hit = false;
        for (String suf : INTERACT_SUFFIX) {
            if (path.endsWith(suf)) {
                hit = true;
                break;
            }
        }
        if (!hit) return;
        e.setSound(quieter(s, 0.95F));
    }

    private static SoundInstance quieter(final SoundInstance src, final float factor) {
        InvocationHandler handler = (proxy, method, args) -> {
            if ("getVolume".equals(method.getName()) && (args == null || args.length == 0)) {
                return src.getVolume() * factor;
            }
            try {
                return method.invoke(src, args);
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        };
        return (SoundInstance) Proxy.newProxyInstance(
                SoundInstance.class.getClassLoader(),
                new Class<?>[]{SoundInstance.class},
                handler);
    }
}
