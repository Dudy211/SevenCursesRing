package com.yuneko.sevencurses.mixin;

import com.yuneko.sevencurses.badluck.CubeHooks;
import com.yuneko.sevencurses.clock.ClockCurseEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Applies the cube's low-durability doubling before vanilla Unbreaking processing. */
@Mixin(ItemStack.class)
public abstract class ItemStackDurabilityMixin {
    @ModifyVariable(method="hurt", at=@At("HEAD"), argsOnly=true, ordinal=0)
    private int sevencurses$badLuckDurability(int amount, int ignored, RandomSource random, ServerPlayer player) {
        ItemStack stack = (ItemStack)(Object)this;
        int a = CubeHooks.adjustDurability(stack, amount, random, player);
        return ClockCurseEvents.adjustDurability(stack, a, player);
    }
}
