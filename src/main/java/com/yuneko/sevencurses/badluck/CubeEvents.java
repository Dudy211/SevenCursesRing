package com.yuneko.sevencurses.badluck;

import com.yuneko.sevencurses.SevenCursesMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LootingLevelEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Standard Forge hooks for the Bad Luck Cube. Server side is authoritative. */
@Mod.EventBusSubscriber(modid = SevenCursesMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CubeEvents {
    private static final String ARROW_CHECKED = "sevencurses:cube_arrow_checked";

    private CubeEvents() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damage(LivingDamageEvent e) {
        if (e.getEntity().level().isClientSide || e.getAmount() <= 0) return;
        if (e.getEntity() instanceof ServerPlayer p && CubeHooks.worn(p)
                && CubeHooks.roll(p, CubeRules.DAMAGE)) {
            e.setAmount(CubeRules.hurt(e.getAmount(), p.experienceLevel));
        }
        Entity source = e.getSource().getEntity();
        if (source instanceof ServerPlayer p && e.getSource().getDirectEntity() == p
                && CubeHooks.worn(p) && !(e.getEntity() instanceof Player)) {
            LivingEntity target = e.getEntity();
            if (target.getHealth() > 1 && e.getAmount() >= target.getHealth()
                    && CubeHooks.roll(p, CubeRules.FINISHER)) {
                e.setAmount(CubeRules.finisher(e.getAmount(), target.getHealth(), false, true));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void critical(CriticalHitEvent e) {
        if (CubeHooks.worn(e.getEntity())
                && (e.isVanillaCritical() || e.getResult() == Event.Result.ALLOW)
                && CubeHooks.roll(e.getEntity(), CubeRules.CRIT)) {
            e.setDamageModifier(1.0F);
            e.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void looting(LootingLevelEvent e) {
        if (e.getDamageSource() != null && CubeHooks.worn(e.getDamageSource().getEntity())) {
            e.setLootingLevel(CubeRules.enchant(e.getLootingLevel()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void drops(LivingDropsEvent e) {
        if (e.getEntity() instanceof Player || e.getEntity().level().isClientSide) return;
        Player p = e.getSource().getEntity() instanceof Player direct
                ? direct : (e.getEntity().getLastHurtByMob() instanceof Player last ? last : null);
        if (CubeHooks.worn(p) && CubeHooks.roll(p, CubeRules.LOOT)) e.getDrops().clear();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void fish(ItemFishedEvent e) {
        if (CubeHooks.worn(e.getEntity()) && CubeHooks.roll(e.getEntity(), CubeRules.FISH)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void arrow(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || e.loadedFromDisk()) return;
        if (!(e.getEntity() instanceof AbstractArrow arrow) || arrow instanceof ThrownTrident
                || arrow.pickup != AbstractArrow.Pickup.ALLOWED
                || !(arrow.getOwner() instanceof Player p)
                || arrow.getPersistentData().getBoolean(ARROW_CHECKED)) return;
        arrow.getPersistentData().putBoolean(ARROW_CHECKED, true);
        if (CubeHooks.worn(p) && CubeHooks.roll(p, CubeRules.ARROW)) {
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void xp(PlayerXpEvent.XpChange e) {
        if (!e.getEntity().level().isClientSide && CubeHooks.worn(e.getEntity())
                && CubeHooks.roll(e.getEntity(), CubeRules.XP)) e.setAmount(0);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void potion(MobEffectEvent.Added e) {
        if (e.getEntity().level().isClientSide || !(e.getEntity() instanceof Player p)
                || !CubeHooks.worn(p) || !CubeHooks.roll(p, CubeRules.POTION)) return;
        e.getEffectInstance().mapDuration(d -> Math.max(1, (int) Math.floor(d * 0.10D)));
    }
}
