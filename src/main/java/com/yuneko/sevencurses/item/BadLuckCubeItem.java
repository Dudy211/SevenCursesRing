package com.yuneko.sevencurses.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import java.util.List;

public final class BadLuckCubeItem extends Item implements ICurioItem {
 public BadLuckCubeItem(Properties p){super(p);}
 @Override public boolean canUnequip(SlotContext c,ItemStack s){return c.getWearer() instanceof Player p&&p.isCreative();}
 @Override public boolean canRightClickEquip(ItemStack s){return true;}
 @Override public void appendHoverText(ItemStack s,Level l,List<Component> t,TooltipFlag f){
  t.add(Component.translatable("item.sevencurses.bad_luck_cube.desc").withStyle(ChatFormatting.GRAY,ChatFormatting.ITALIC));
  t.add(Component.translatable("item.sevencurses.bad_luck_cube.effect").withStyle(ChatFormatting.DARK_GRAY));
  t.add(Component.translatable("item.sevencurses.bad_luck_cube.slot").withStyle(ChatFormatting.GOLD));
 }
}
