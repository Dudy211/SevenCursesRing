package com.yuneko.sevencurses.clock;

import com.yuneko.sevencurses.item.SevenCursesItems;
import net.minecraft.world.entity.LivingEntity;
import top.theillusivec4.curios.api.CuriosApi;

/** 时刻钟：由世界时间算出当前生效的时针/分针符文下标。 */
public final class ClockRunes {
    public static final int HOURS = 24;
    public static final int MINUTES = 60;

    private ClockRunes() {
    }

    /** 第 x 枚时符在 [x−0.5, x+0.5) 小时生效；tick 0 = 06:00。 */
    public static int hourIndex(long dayTime) {
        return (int) Math.floorMod(Math.floorDiv(dayTime + 6500L, 1000L), 24L);
    }

    /** 第 x 枚分符在 [x−0.5, x+0.5) 分钟生效。 */
    public static int minuteIndex(long dayTime) {
        return (int) Math.floorMod(Math.floorDiv((dayTime + 6000L) * 60L + 500L, 1000L), 60L);
    }

    public static boolean worn(LivingEntity entity) {
        if (entity == null) return false;
        return CuriosApi.getCuriosInventory(entity)
                .map(h -> h.isEquipped(SevenCursesItems.CLOCK_CURSE.get()))
                .orElse(false);
    }
}
