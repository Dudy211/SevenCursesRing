package com.yuneko.sevencurses.mixin;

import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 时刻钟 54 回迟：读写 FoodData 的私有 tickTimer（自然恢复计时）。 */
@Mixin(FoodData.class)
public interface FoodDataAccessor {

    @Accessor("tickTimer")
    int getTickTimer();

    @Accessor("tickTimer")
    void setTickTimer(int value);
}
