package com.yuneko.sevencurses.mixin;

import com.yuneko.sevencurses.badluck.CubeHooks;
import com.yuneko.sevencurses.badluck.CubeRules;
import com.yuneko.sevencurses.clock.ClockRunes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** "漏了一口": standard Player.eat path loses the food nutrition/saturation once. */
@Mixin(Player.class)
public abstract class PlayerFoodMixin {

    /** 时刻钟 19 食薄：食物营养 −5% 的小数累计（避免每口都因取整变成 0 或 -1）。 */
    private static final Map<UUID, Double> sevencurses$foodLoss = new HashMap<>();

    @Redirect(method="eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
            at=@At(value="INVOKE", target="Lnet/minecraft/world/food/FoodData;eat(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)V"))
    private void sevencurses$food(FoodData data, Item item, ItemStack stack, net.minecraft.world.entity.LivingEntity eater) {
        if (CubeHooks.worn(eater) && CubeHooks.roll((Player)eater, CubeRules.FOOD)) {
            var food=stack.getFoodProperties(eater);
            if (food != null) {
                data.eat((int)Math.floor(food.getNutrition()*0.0D), 0.0F);
                return;
            }
        }
        data.eat(item, stack, eater);
        // 时刻钟的进食类分符
        if (eater instanceof Player pl && ClockRunes.worn(pl)) {
            int m = ClockRunes.minuteIndex(pl.level().getDayTime());
            var fp = stack.getFoodProperties(eater);
            if (fp != null) {
                if (m == 19) {
                    // 食薄：食物提供的营养 −5%（小数累计，攒够 1 点再扣）
                    UUID id = pl.getUUID();
                    double acc = sevencurses$foodLoss.getOrDefault(id, 0.0D) + fp.getNutrition() * 0.05D;
                    int loss = (int) acc;
                    if (loss > 0) {
                        data.setFoodLevel(Math.max(0, data.getFoodLevel() - loss));
                        acc -= loss;
                    }
                    sevencurses$foodLoss.put(id, acc);
                }
                if (m == 56) {
                    // 空腹：食物提供的饱和度 −5%
                    data.setSaturation(data.getSaturationLevel() * 0.95F);
                }
            }
        }
    }
}
