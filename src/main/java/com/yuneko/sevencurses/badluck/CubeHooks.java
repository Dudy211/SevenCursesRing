package com.yuneko.sevencurses.badluck;

import com.yuneko.sevencurses.item.SevenCursesItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import top.theillusivec4.curios.api.CuriosApi;
import java.util.function.Consumer;

public final class CubeHooks {
    private static final ThreadLocal<Player> LOOT_ACTOR=new ThreadLocal<>();
    private CubeHooks() {}
    public static boolean worn(Entity entity) {
        if (!(entity instanceof net.minecraft.world.entity.LivingEntity p)) return false;
        return CuriosApi.getCuriosInventory(p).map(h -> h.isEquipped(SevenCursesItems.BAD_LUCK_CUBE.get())).orElse(false);
    }
    public static boolean roll(Player p,int threshold) { return CubeRules.roll(p.getRandom().nextInt(10000),threshold); }
    public static Player actor(LootContext c) {
        Entity e=c.getParamOrNull(LootContextParams.LAST_DAMAGE_PLAYER);
        if (e==null) e=c.getParamOrNull(LootContextParams.KILLER_ENTITY);
        if (e==null) e=c.getParamOrNull(LootContextParams.THIS_ENTITY);
        if (e instanceof Projectile pr) e=pr.getOwner();
        return e instanceof Player p?p:null;
    }
    /** Scope only the generation call, restoring the previous actor even if a mod throws. */
    public static void raw(LootTable table,LootContext c,Consumer<ItemStack> output) {
        Player prev=LOOT_ACTOR.get(), p=actor(c);
        if(p==null) LOOT_ACTOR.remove();else LOOT_ACTOR.set(p);
        try { table.getRandomItemsRaw(c,output); }
        finally { if(prev==null)LOOT_ACTOR.remove();else LOOT_ACTOR.set(prev); }
    }
    public static int adjustLootEnchantment(Enchantment enchant, int original, LootContext context) {
        Player p=actor(context);
        return enchant==Enchantments.BLOCK_FORTUNE && worn(p) ? CubeRules.enchant(original) : original;
    }
    public static void finishLoot(LootContext c,java.util.List<ItemStack> generated) {
        // Living mobs use LivingDropsEvent once, including their mod-added captured drops.
        Entity self=c.getParamOrNull(LootContextParams.THIS_ENTITY);
        if (self instanceof LivingEntity && !(self instanceof Player)) return;
        Player p=actor(c);
        if(worn(p) && roll(p,CubeRules.LOOT)) generated.clear();
    }
    public static int adjustDurability(ItemStack stack, int amount, net.minecraft.util.RandomSource random, ServerPlayer player) {
        if (!worn(player)) return amount;
        return CubeRules.wear(amount, stack.getDamageValue(), stack.getMaxDamage(), random.nextInt(10000) < CubeRules.DURABILITY);
    }
}
