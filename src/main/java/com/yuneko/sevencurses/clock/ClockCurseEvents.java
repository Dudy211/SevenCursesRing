package com.yuneko.sevencurses.clock;

import com.yuneko.sevencurses.SevenCursesMod;
import com.yuneko.sevencurses.mixin.FoodDataAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingBreatheEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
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
    private static final UUID RIDE = UUID.fromString("6f46b8a2-0c87-4a6f-b23d-0a5a51ec0007");

    /** 25 骑迟：记住玩家正在骑的坐骑，下来 / 换乘 / 换分钟时撤掉修饰符。 */
    private static final Map<UUID, LivingEntity> LAST_MOUNT = new HashMap<>();
    /** 59 血痕：本 tick 受过伤 → 下一 tick 多扣 1 点无敌时间。 */
    private static final Set<UUID> BLOOD_SCAR = new HashSet<>();
    /** 54 回迟：每个恢复周期已经推迟了几 tick（最多 2 tick = 0.1 秒）。 */
    private static final Map<UUID, Integer> REGEN_DELAY = new HashMap<>();
    /** 51 眠浅：上床时的生命值，用来算「床跳过的一夜恢复了多少」。 */
    private static final Map<UUID, Float> SLEEP_HEALTH = new HashMap<>();
    /** 42 震退：伤害事件里记下「攻击者戴着时刻钟」，给同一次 hurt 的击退事件用。 */
    private static final ThreadLocal<Player> KB_ATTACKER = new ThreadLocal<>();
    /** 32 修损：PlayerXpEvent.PickupXp 里置位 → ExperienceOrb 的修补附魔效率 ×0.95。 */
    public static final ThreadLocal<Boolean> MENDING_DISCOUNT = ThreadLocal.withInitial(() -> Boolean.FALSE);
    /** 18 药淡：瞬时药水（applyInstantenousEffect）期间 +1，用来识别「治疗药水」。 */
    public static int instantHealDepth = 0;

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
            // 21~24：冲刺 / 潜行 / 游泳 / 攀爬速度
            if (m == 21 && p.isSprinting()) speed *= 0.96;
            if (m == 22 && p.isShiftKeyDown()) speed *= 0.96;
            if (m == 23 && p.isSwimming()) speed *= 0.96;
            if (m == 24 && p.onClimbable()) speed *= 0.95;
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

        // 25 骑迟：坐骑移动速度 −4%
        LivingEntity mount = p.getVehicle() instanceof LivingEntity le ? le : null;
        LivingEntity prev = LAST_MOUNT.get(p.getUUID());
        boolean rideSlow = worn && m == 25;
        if (prev != null && (prev != mount || !rideSlow)) {
            mulLiving(prev, Attributes.MOVEMENT_SPEED, RIDE, 1.0D);
            LAST_MOUNT.remove(p.getUUID());
        }
        if (mount != null && rideSlow) {
            mulLiving(mount, Attributes.MOVEMENT_SPEED, RIDE, 0.96D);
            LAST_MOUNT.put(p.getUUID(), mount);
        }

        // 54 回迟：自然恢复开始前延迟 +0.1 秒（+2 tick，每个恢复周期只推两次）
        if (worn && m == 54 && p.isHurt() && p.getFoodData().getFoodLevel() >= 18) {
            FoodDataAccessor food = (FoodDataAccessor) p.getFoodData();
            int t = food.getTickTimer();
            if (t == 1) {
                int c = REGEN_DELAY.getOrDefault(p.getUUID(), 0);
                if (c < 2) {
                    food.setTickTimer(0);
                    REGEN_DELAY.put(p.getUUID(), c + 1);
                }
            } else if (t == 0 || t > 2) {
                REGEN_DELAY.remove(p.getUUID());
            }
        } else {
            REGEN_DELAY.remove(p.getUUID());
        }

        // 59 血痕：受伤后的无敌时间 −3%（多扣 1 tick）
        if (BLOOD_SCAR.remove(p.getUUID()) && p.invulnerableTime > 0) {
            p.invulnerableTime -= 1;
        }

        // 51 眠浅：床上睡过一夜的恢复量 −5%
        if (p.isSleeping()) {
            SLEEP_HEALTH.putIfAbsent(p.getUUID(), p.getHealth());
        } else {
            Float start = SLEEP_HEALTH.remove(p.getUUID());
            if (start != null && worn && m == 51) {
                float gain = p.getHealth() - start;
                if (gain > 0.01F) p.setHealth(p.getHealth() - gain * 0.05F);
            }
        }

        // 32 修损的开关只在同一次拾取的调用栈里有效：tick 结束清掉
        MENDING_DISCOUNT.set(Boolean.FALSE);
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

    private static void mulLiving(LivingEntity e, Attribute attr, UUID id, double factor) {
        AttributeInstance inst = e.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (factor != 1.0D) {
            inst.addTransientModifier(new AttributeModifier(id, "sevencurses.clock.ride",
                    factor - 1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));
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
        KB_ATTACKER.set(null);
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
            // 30 失佑：保护类附魔的效果 −5%（把附魔减伤按 0.95 倍重算）
            if (m == 30) {
                int prot = EnchantmentHelper.getDamageProtection(vp.getArmorSlots(), src);
                if (prot > 0) {
                    double p0 = Math.min(prot, 20);
                    double before = 1.0D - p0 / 25.0D;
                    double after = 1.0D - (p0 * 0.95D) / 25.0D;
                    if (before > 0.0D) factor *= after / before;
                }
            }
            // 59 血痕：记一笔，下一 tick 把无敌时间多扣 1 tick
            if (m == 59) BLOOD_SCAR.add(vp.getUUID());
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
            // 40 盲行：远处（>3 格）目标的命中判定不利 −3%
            if (melee && m == 40 && ap.distanceTo(victim) > 3.0D) factor *= 0.97;
            // 42 震退：这一下造成的击退 −5%
            if (m == 42) KB_ATTACKER.set(ap);
        }

        if (attacker instanceof OwnableEntity own && own.getOwner() instanceof Player op && ClockRunes.worn(op)) {
            int h = hour(op), m = minute(op);
            if (h == 3) factor *= 0.75;
            if (h == 12) factor *= 0.85;
            if (m == 11) factor *= 0.96;
        }

        if (factor != 1.0D) e.setAmount((float) (e.getAmount() * factor));
    }

    /** 42 震退：抓同一次受伤的击退事件（伤害事件里已把攻击者记进 ThreadLocal）。 */
    @SubscribeEvent
    public static void onKnockback(LivingKnockBackEvent e) {
        Player ap = KB_ATTACKER.get();
        KB_ATTACKER.remove();
        if (ap != null && ClockRunes.worn(ap) && minute(ap) == 42) {
            e.setStrength(e.getStrength() * 0.95F);
        }
    }

    /** 5 裂盾：格挡效率 −20%。 */
    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent e) {
        if (e.getEntity().level().isClientSide) return;
        if (!(e.getEntity() instanceof Player p) || !ClockRunes.worn(p)) return;
        if (hour(p) == 5) e.setBlockedDamage(e.getBlockedDamage() * 0.80F);
    }

    /** 43 误射：刚射出的投射物散布 +5%。 */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide) return;
        if (!(e.getEntity() instanceof Projectile proj)) return;
        if (!(proj.getOwner() instanceof Player p) || !ClockRunes.worn(p)) return;
        if (minute(p) != 43) return;
        Vec3 v = proj.getDeltaMovement();
        double sp = v.length();
        if (sp < 0.05D) return;
        RandomSource r = p.getRandom();
        double spread = sp * 0.05D;
        proj.setDeltaMovement(
                v.x + (r.nextDouble() - 0.5D) * 2.0D * spread,
                v.y + (r.nextDouble() - 0.5D) * spread,
                v.z + (r.nextDouble() - 0.5D) * 2.0D * spread);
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
        // 18 药淡：治疗药水的即时治疗量 −5%（瞬时药水生效期间才会有这个标记）
        if (m == 18 && instantHealDepth > 0) f *= 0.95;
        // 46 封脉：生命恢复状态效果 −5%
        if (m == 46 && p.hasEffect(MobEffects.REGENERATION)) f *= 0.95;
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

    /** 32 修损：拾取经验球时给修补附魔效率打 95 折（ExperienceOrbMixin 读这个标记）。 */
    @SubscribeEvent
    public static void onPickupXp(PlayerXpEvent.PickupXp e) {
        Player p = e.getEntity();
        if (p.level().isClientSide) return;
        if (ClockRunes.worn(p) && minute(p) == 32) {
            MENDING_DISCOUNT.set(Boolean.TRUE);
        }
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

    /** 玩家下线：清掉挂着的坐骑修饰符和临时表。 */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        Player p = e.getEntity();
        LivingEntity m = LAST_MOUNT.remove(p.getUUID());
        if (m != null) mulLiving(m, Attributes.MOVEMENT_SPEED, RIDE, 1.0D);
        BLOOD_SCAR.remove(p.getUUID());
        REGEN_DELAY.remove(p.getUUID());
        SLEEP_HEALTH.remove(p.getUUID());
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
