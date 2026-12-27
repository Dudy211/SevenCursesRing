package com.yuneko.sevencurses.mixin;

import com.yuneko.sevencurses.clock.ClockCurseEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 时刻钟 18 药淡：标记「现在正在结算瞬时药水」——供 LivingHealEvent 识别治疗药水。 */
@Mixin(MobEffect.class)
public abstract class MobEffectMixin {

    @Inject(method = "applyInstantenousEffect(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/LivingEntity;ID)V",
            at = @At("HEAD"))
    private void sevencurses$instantHead(Entity source, Entity indirect, LivingEntity target, int amp, double prox, CallbackInfo ci) {
        ClockCurseEvents.instantHealDepth++;
    }

    @Inject(method = "applyInstantenousEffect(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/LivingEntity;ID)V",
            at = @At("RETURN"))
    private void sevencurses$instantReturn(Entity source, Entity indirect, LivingEntity target, int amp, double prox, CallbackInfo ci) {
        ClockCurseEvents.instantHealDepth--;
    }
}
