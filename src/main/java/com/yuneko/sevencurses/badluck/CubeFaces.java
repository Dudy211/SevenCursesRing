package com.yuneko.sevencurses.badluck;

/**
 * 非洲立方六面：面顺序 = 贴图展开图单元格顺序 = 立方体几何。
 *
 * <p>0 空(top) / 1 贪(left) / 2 危(front) / 3 衰(right) / 4 耗(back) / 5 漏(bottom)。
 * 每面两条诅咒（共 12 条，与 {@link CubeRules} 一一对应）。
 */
public final class CubeFaces {

    /** chance 为 null 表示「恒定」（不掷骰子）。 */
    public record Curse(String nameKey, String chance) {}

    /** color = 0xRRGGBB 主题色（图标 / 面名小字用）。 */
    public record Face(String nameKey, int color, Curse... curses) {}

    public static final CubeFaces.Curse LOOT = new CubeFaces.Curse("sevencurses.cube.curse.loot", "32.5%");
    public static final CubeFaces.Curse XP = new CubeFaces.Curse("sevencurses.cube.curse.xp", "32.5%");
    public static final CubeFaces.Curse FORTUNE = new CubeFaces.Curse("sevencurses.cube.curse.fortune", null);
    public static final CubeFaces.Curse LOOTING = new CubeFaces.Curse("sevencurses.cube.curse.looting", null);
    public static final CubeFaces.Curse DAMAGE = new CubeFaces.Curse("sevencurses.cube.curse.damage", "79.9%");
    public static final CubeFaces.Curse FINISHER = new CubeFaces.Curse("sevencurses.cube.curse.finisher", "16.6%");
    public static final CubeFaces.Curse CRIT = new CubeFaces.Curse("sevencurses.cube.curse.crit", "66.6%");
    public static final CubeFaces.Curse ARROW = new CubeFaces.Curse("sevencurses.cube.curse.arrow", "49.9%");
    public static final CubeFaces.Curse DURABILITY = new CubeFaces.Curse("sevencurses.cube.curse.durability", "49.9%");
    public static final CubeFaces.Curse POTION = new CubeFaces.Curse("sevencurses.cube.curse.potion", "16.6%");
    public static final CubeFaces.Curse FOOD = new CubeFaces.Curse("sevencurses.cube.curse.food", "29.9%");
    public static final CubeFaces.Curse FISH = new CubeFaces.Curse("sevencurses.cube.curse.fish", "38.8%");

    public static final CubeFaces.Face[] FACES = {
            new CubeFaces.Face("sevencurses.cube.face.empty", 0xA7B0C4, LOOT, XP),
            new CubeFaces.Face("sevencurses.cube.face.greed", 0xE8C46A, FORTUNE, LOOTING),
            new CubeFaces.Face("sevencurses.cube.face.peril", 0xE07A72, DAMAGE, FINISHER),
            new CubeFaces.Face("sevencurses.cube.face.wither", 0x8FCB8A, CRIT, ARROW),
            new CubeFaces.Face("sevencurses.cube.face.wear", 0x7FB3E0, DURABILITY, POTION),
            new CubeFaces.Face("sevencurses.cube.face.leak", 0xC89BE0, FOOD, FISH),
    };

    private CubeFaces() {
    }
}
