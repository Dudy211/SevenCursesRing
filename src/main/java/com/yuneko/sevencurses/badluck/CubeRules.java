package com.yuneko.sevencurses.badluck;

/** Pure rules, shared by hooks and deterministic tests. Chances are in ten-thousandths. */
public final class CubeRules {
    public static final int LOOT=3250, DAMAGE=7990, CRIT=6660, DURABILITY=4990,
            FISH=3880, FINISHER=1660, XP=3250, ARROW=4990, POTION=1660, FOOD=2990;
    private CubeRules() {}
    public static boolean roll(int sample,int threshold) { return sample>=0 && sample<threshold; }
    public static int enchant(int level) { return Math.max(0,level-3); }
    public static float hurt(float amount,int level) {
        double result=amount*(level<=0?.5:level);
        return (float)Math.min(Float.MAX_VALUE,result);
    }
    public static int wear(int amount,int damage,int max,boolean hit) {
        if (!hit || amount<=0 || max<=0 || max-damage>max*.1) return amount;
        return (int)Math.min(Integer.MAX_VALUE,(long)amount*2);
    }
    public static float finisher(float damage,float health,boolean used,boolean hit) {
        return !used && hit && health>1 && damage>=health ? health-1 : damage;
    }
}
