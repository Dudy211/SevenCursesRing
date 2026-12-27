package com.yuneko.sevencurses.mixin;

import com.yuneko.sevencurses.badluck.CubeHooks;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Makes the standard Fortune loot function see Fortune III as Fortune 0 while the cube is worn. */
@Mixin(ApplyBonusCount.class)
public abstract class ApplyBonusCountMixin {
    @Redirect(method="run", at=@At(value="INVOKE", target="Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getItemEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;Lnet/minecraft/world/item/ItemStack;)I"))
    private int sevencurses$fortune(Enchantment enchantment, ItemStack stack, ItemStack generated, LootContext context) {
        int level=EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack);
        return CubeHooks.adjustLootEnchantment(enchantment, level, context);
    }
}
