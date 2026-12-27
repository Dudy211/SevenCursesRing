package com.yuneko.sevencurses.mixin;

import com.yuneko.sevencurses.clock.ClockCurseEvents;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 时刻钟 32 修损：修补附魔的修复效率 ×0.95（概率由 PickupXp 里的 ThreadLocal 决定）。 */
@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {

    @Redirect(method = "repairPlayerItems(Lnet/minecraft/world/entity/player/Player;I)I",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getXpRepairRatio()F"))
    private float sevencurses$mending(ItemStack stack) {
        float base = stack.getXpRepairRatio();
        return Boolean.TRUE.equals(ClockCurseEvents.MENDING_DISCOUNT.get()) ? base * 0.95F : base;
    }
}
