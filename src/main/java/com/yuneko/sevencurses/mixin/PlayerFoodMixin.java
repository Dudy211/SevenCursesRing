package com.yuneko.sevencurses.mixin;

import com.yuneko.sevencurses.badluck.CubeHooks;
import com.yuneko.sevencurses.badluck.CubeRules;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** "漏了一口": standard Player.eat path loses the food nutrition/saturation once. */
@Mixin(Player.class)
public abstract class PlayerFoodMixin {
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
    }
}
