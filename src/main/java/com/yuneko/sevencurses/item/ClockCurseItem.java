package com.yuneko.sevencurses.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;

/** 时刻钟：独立的 Curios 饰品。 */
public final class ClockCurseItem extends Item implements ICurioItem {
    public ClockCurseItem(Properties props) {
        super(props);
    }

    @Override
    public boolean canUnequip(SlotContext ctx, ItemStack stack) {
        return ctx.getWearer() instanceof Player p && p.isCreative();
    }

    @Override
    public boolean canRightClickEquip(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.sevencurses.clock_curse.desc")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("item.sevencurses.clock_curse.effect")
                .withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("item.sevencurses.clock_curse.slot")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.sevencurses.clock_curse.pending")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
