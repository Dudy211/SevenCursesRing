package com.yuneko.sevencurses.item;

import com.yuneko.sevencurses.SevenCursesMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * 物品 + 创造模式物品栏注册（双端）。
 */
public final class SevenCursesItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, SevenCursesMod.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SevenCursesMod.MODID);

    public static final RegistryObject<SevenCursesRingItem> SEVEN_CURSES_RING =
            ITEMS.register("seven_curses_ring",
                    () -> new SevenCursesRingItem(new Item.Properties()
                            .rarity(Rarity.EPIC)
                            .stacksTo(1)));

    /** 时刻钟 —— 时间符文的诅咒饰品（tooltip 自绘钟面）。 */
    public static final RegistryObject<ClockCurseItem> CLOCK_CURSE =
            ITEMS.register("clock_curse", () -> new ClockCurseItem(new Item.Properties()
                    .rarity(Rarity.EPIC).stacksTo(1)));

    /** 非洲立方 —— 把脸黑变成可佩戴的持续诅咒。 */
    public static final RegistryObject<BadLuckCubeItem> BAD_LUCK_CUBE =
            ITEMS.register("bad_luck_cube", () -> new BadLuckCubeItem(new Item.Properties()
                    .rarity(Rarity.EPIC).stacksTo(1)));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("seven_curses",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.sevencurses"))
                    .icon(() -> new ItemStack(SEVEN_CURSES_RING.get()))
                    .displayItems((params, output) -> {
                        output.accept(SEVEN_CURSES_RING.get());
                        output.accept(CLOCK_CURSE.get());
                        output.accept(BAD_LUCK_CUBE.get());
                    })
                    .build());

    private SevenCursesItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
    }
}
