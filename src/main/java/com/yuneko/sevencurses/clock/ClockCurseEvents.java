package com.yuneko.sevencurses.clock;

import com.yuneko.sevencurses.SevenCursesMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/** 时刻钟的诅咒效果实现：跟着指针走的时符（大削弱）与分符（小削弱）。 */
@Mod.EventBusSubscriber(modid = SevenCursesMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClockCurseEvents {

    private static final UUID SPEED = UUID.fromString("6f46b8a2-0c87-4a6f-b23d-0a5a51ec0001");
    private static final UUID HEALTH = UUID.fromString("6f46b8a2-0c87-4a6f-b23d-0a5a51ec0002");
    private static final UUID ARMOR = UUID.fromString("6f46b8a2-0c87-4a6f-b23d-0a5a51ec0003");
    private static final UUID TOUGH = UUID.fromString("6f46b8a2-0c87-4a6f-b23d-0a5a51ec0004");
    private static final UUID ATTACK = UUID.fromString("6f46b8a2-0c87-4a6f-b23d-0a5a51ec0005");
    private static final UUID KB = UUID.fromString("6f46b8a2-0c87-4a6f-b23d-0a5a51ec0006");

    private ClockCurseEvents() {
    }

    private static int hour(Player p) {
        return ClockRunes.hourIndex(p.level().getDayTime());
    }

    private static int minute(Player p) {
        return ClockRunes.minuteIndex(p.level().getDayTime());
    }

    /* ---------------- 属性类（每 tick 重算，自动撤掉） ---------------- */

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.level().isClientSide) return;
        Player p = e.player;
        boolean worn = ClockRunes.worn(p);
        int h = hour(p), m = minute(p);
        double speed = 1.0, hp = 1.0, armor = 1.0, tough = 1.0, atk = 1.0, kb = 0.0;
        float exhaust = 0.0F;
        if (worn) {
            if (h == 8) speed *= 0.85;
            if (h == 12) speed *= 0.90;
            if (m == 49 && p.getFoodData().getFoodLevel() < 20) speed *= 0.97;
            if (m == 47 && p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) speed *= 0.97;
            if (m == 52 && onIce(p)) speed *= 0.96;
            if (h == 6) hp *= 0.85;
            if (h == 4) armor *= 0.80;
            if (m == 12) armor *= 0.96;
            if (m == 13) tough *= 0.95;
            if (m == 39) atk *= 0.96;
            if (m == 14) kb -= 0.05;
            if (h == 13) exhaust += 0.005F;
            if (m == 50) exhaust += 0.002F;
            if (m == 20 && p.isSprinting()) exhaust += 0.005F;
        }
        mul(p, Attributes.MOVEMENT_SPEED, SPEED, speed);
        mul(p, Attributes.MAX_HEALTH, HEALTH, hp);
        mul(p, Attributes.ARMOR, ARMOR, armor);
        mul(p, Attributes.ARMOR_TOUGHNESS, TOUGH, tough);
        mul(p, Attributes.ATTACK_SPEED, ATTACK, atk);
        add(p, Attributes.KNOCKBACK_RESISTANCE, KB, kb);
        if (exhaust > 0.0F) p.causeFoodExhaustion(exhaust);
    }

    private static void mul(Player p, Attribute attr, UUID id, double factor) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (factor != 1.0D) {
            inst.addTransientModifier(new AttributeModifier(id, "sevencurses.clock",
                    factor - 1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    private static void add(Player p, Attribute attr, UUID id, double amount) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (amount != 0.0D) {
            inst.addTransientModifier(new AttributeModifier(id, "sevencurses.clock",
                    amount, AttributeModifier.Operation.ADDITION));
        }
    }

    private static boolean onIce(Player p) {
        var b = p.level().getBlockState(p.blockPosition().below()).getBlock();
        return b == Blocks.ICE || b == Blocks.PACKED_ICE || b == Blocks.BLUE_ICE || b == Blocks.FROSTED_ICE;
    }

    /* ---------------- 伤害类 ---------------- */

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent e) {
        if (e.getEntity().level().isClientSide || e.getAmount() <= 0.0F) return;
        LivingEntity victim = e.getEntity();
        DamageSource src = e.getSource();
        double factor = 1.0D;

        if (victim instanceof Player vp && ClockRunes.worn(vp)) {
            int h = hour(vp), m = minute(vp);
            if (h == 14 && src.is(DamageTypeTags.IS_FIRE)) factor *= 1.25;
            if (h == 15 && src.is(DamageTypeTags.IS_FREEZING)) factor *= 1.25;
            if (h == 16 && src.is(DamageTypeTags.IS_LIGHTNING)) factor *= 1.25;
            if (h == 17 && isPoison(src)) factor *= 1.25;
            if (h == 18 && src.is(DamageTypeTags.IS_FALL)) factor *= 1.30;
            if (h == 19 && src.is(DamageTypeTags.IS_DROWNING)) factor *= 1.30;
            if (h == 20 && src.is(DamageTypes.WITHER)) factor *= 1.25;
            if (h == 21 && isMagic(src)) factor *= 1.20;
            if (h == 22 && isMobMelee(src)) factor *= 1.20;
            if (m == 15) factor *= 1.03;
            if (m == 16 && vp.getHealth() < vp.getMaxHealth() * 0.5F) factor *= 1.05;
            if (m == 26 && src.is(DamageTypeTags.IS_FALL)) factor *= 1.05;
            if (m == 44 && armorDamaged(vp)) factor *= 1.05;
            if (m == 57 && inDangerBlock(vp)) factor *= 1.03;
            if (m == 48 && isMobMelee(src)) {
                vp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 2, 0, false, false, false));
            }
            if (m == 53 && src.is(DamageTypeTags.IS_FIRE)) {
                vp.setRemainingFireTicks(Math.max(vp.getRemainingFireTicks(), 0) + 4);
            }
        }

        Entity attacker = src.getEntity();
        if (attacker instanceof Player ap && ClockRunes.worn(ap)) {
            int h = hour(ap), m = minute(ap);
            boolean melee = src.getDirectEntity() == ap;
            boolean proj = src.getDirectEntity() instanceof Projectile;
            boolean magic = isMagic(src);
            ItemStack weapon = ap.getMainHandItem();
            if (melee && h == 0) factor *= 0.80;
            if (proj && h == 1) factor *= 0.80;
            if (magic && h == 2) factor *= 0.80;
            if (magic && h == 12) factor *= 0.90;
            if (melee && m == 0 && weapon.getItem() instanceof SwordItem) factor *= 0.95;
            if (melee && m == 1 && weapon.getItem() instanceof AxeItem) factor *= 0.95;
            if (proj && m == 2 && weapon.getItem() instanceof CrossbowItem) factor *= 0.95;
            if (src.getDirectEntity() instanceof AbstractArrow && m == 3) factor *= 0.95;
            if (m == 4 && isThrown(src)) factor *= 0.95;
            if (m == 5 && src.is(DamageTypeTags.IS_EXPLOSION)) factor *= 0.95;
            if (m == 6 && magic) factor *= 0.97;
            if (m == 7 && src.is(DamageTypeTags.IS_FIRE)) factor *= 0.95;
            if (m == 8 && src.is(DamageTypeTags.IS_FREEZING)) factor *= 0.95;
            if (m == 9 && src.is(DamageTypeTags.IS_LIGHTNING)) factor *= 0.95;
            if (m == 10 && isPoison(src)) factor *= 0.95;
            if (m == 33 && victim.getMobType() == net.minecraft.world.entity.MobType.UNDEAD) factor *= 0.95;
            if (m == 34 && victim.getMobType() != net.minecraft.world.entity.MobType.UNDEAD) factor *= 0.95;
        }

        if (attacker instanceof OwnableEntity own && own.getOwner() instanceof Player op && ClockRunes.worn(op)) {
            int h = hour(op), m = minute(op);
            if (h == 3) factor *= 0.75;
            if (h == 12) factor *= 0.85;
            if (m == 11) factor *= 0.96;
        }

        if (factor != 1.0D) e.setAmount((float) (e.getAmount() * factor));
    }

    private static boolean isMagic(DamageSource s) {
        return s.is(DamageTypeTags.WITCH_RESISTANT_TO);
    }

    private static boolean isPoison(DamageSource s) {
        return s.is(DamageTypes.MAGIC) && s.getEntity() == null;
    }

    private static boolean isMobMelee(DamageSource s) {
        Entity e = s.getEntity();
        return e instanceof LivingEntity && !(e instanceof Player) && s.getDirectEntity() == e;
    }

    private static boolean isThrown(DamageSource s) {
        Entity e = s.getDirectEntity();
        return e instanceof ThrownPotion || e instanceof Snowball || e instanceof ThrownEgg || e instanceof ThrownEnderpearl;
    }

    private static boolean armorDamaged(Player p) {
        for (ItemStack s : p.getArmorSlots()) {
            if (s.isDamageableItem() && s.getDamageValue() > 0) return true;
        }
        return false;
    }

    private static boolean inDangerBlock(Player p) {
        return p.isInLava() || p.isOnFire() || p.isInPowderSnow
                || p.level().getBlockState(p.blockPosition()).is(Blocks.CACTUS);
    }

    /* ---------------- 治疗 / 经验 / 挖掘 / 呼吸 / 跳跃 / 药水 ---------------- */

    @SubscribeEvent
    public static void onHeal(LivingHealEvent e) {
        if (e.getEntity().level().isClientSide) return;
        if (!(e.getEntity() instanceof Player p) || !ClockRunes.worn(p)) return;
        int h = hour(p), m = minute(p);
        double f = 1.0;
        if (h == 7) f *= 0.75;
        if (m == 17) f *= 0.96;
        if (f != 1.0) e.setAmount((float) (e.getAmount() * f));
    }

    @SubscribeEvent
    public static void onXp(PlayerXpEvent.XpChange e) {
        if (e.getEntity().level().isClientSide) return;
        Player p = e.getEntity();
        if (!ClockRunes.worn(p)) return;
        int h = hour(p), m = minute(p);
        double f = 1.0;
        if (h == 23) f *= 0.75;
        if (m == 31) f *= 0.95;
        if (f != 1.0) e.setAmount((int) Math.round(e.getAmount() * f));
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed e) {
        Player p = e.getEntity();
        if (p.level().isClientSide || !ClockRunes.worn(p)) return;
        int h = hour(p), m = minute(p);
        double f = 1.0;
        BlockState st = e.getState();
        if (h == 10) f *= 0.75;
        if (m == 35 && p.isInWater()) f *= 0.95;
        if (m == 36 && st.is(BlockTags.MINEABLE_WITH_PICKAXE)) f *= 0.96;
        if (m == 37 && st.getBlock().getDescriptionId().contains("_ore")) f *= 0.95;
        if (f != 1.0) e.setNewSpeed((float) (e.getNewSpeed() * f));
    }

    @SubscribeEvent
    public static void onBreathe(LivingBreatheEvent e) {
        if (e.getEntity().level().isClientSide) return;
        if (!(e.getEntity() instanceof Player p) || !ClockRunes.worn(p)) return;
        if (e.canBreathe()) return;
        int h = hour(p), m = minute(p);
        double f = 1.0;
        if (h == 11) f *= 1.40;
        if (m == 27) f *= 1.05;
        if (f != 1.0) e.setConsumeAirAmount(Math.max(1, (int) Math.round(e.getConsumeAirAmount() * f)));
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent e) {
        if (!(e.getEntity() instanceof Player p) || p.level().isClientSide) return;
        if (!ClockRunes.worn(p) || hour(p) != 9) return;
        var v = p.getDeltaMovement();
        p.setDeltaMovement(v.x, v.y * 0.8D, v.z);
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Added e) {
        if (e.getEntity().level().isClientSide) return;
        if (!(e.getEntity() instanceof Player p) || !ClockRunes.worn(p)) return;
        if (minute(p) == 45) {
            e.getEffectInstance().mapDuration(d -> Math.max(1, (int) Math.floor(d * 0.95D)));
        }
    }

    /** 磨损 / 裂甲：工具、护甲的耐久消耗 +5%。 */
    public static int adjustDurability(ItemStack stack, int amount, ServerPlayer player) {
        if (amount <= 0 || player == null || !ClockRunes.worn(player)) return amount;
        int m = minute(player);
        boolean armor = stack.getItem() instanceof ArmorItem;
        if ((m == 38 && !armor) || (m == 58 && armor)) {
            return Math.max(amount, (int) Math.ceil(amount * 1.05D));
        }
        return amount;
    }
}
