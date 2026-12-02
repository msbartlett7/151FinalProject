/**
 * Battle spells. Each has a different trade-off between accuracy, damage, and how often it can be
 * cast. Limited uses reset at the start of every battle. Spells scale with the caster's attack, so
 * gear that raises attack also strengthens spells.
 */
public enum Spell {
    FIREBALL("Fireball", 1, "Wild damage"),
    MAGIC_MISSILE("Magic Missile", -1, "Steady, softer hits"),
    CHAIN_LIGHTNING("Chain Lightning", 2, "Hits every opponent");

    /** Fireball needs a d20 roll this much lower than a normal attack. */
    public static final int FIREBALL_ACCURACY_BONUS = 6;
    /** Fireball rolls damage from the caster's attack up to this many times their attack. */
    public static final int FIREBALL_MAX_MULTIPLIER = 4;

    private final String displayName;
    private final int usesPerBattle;
    private final String summary;

    Spell(String displayName, int usesPerBattle, String summary) {
        this.displayName = displayName;
        this.usesPerBattle = usesPerBattle;
        this.summary = summary;
    }

    public String getName() { return displayName; }
    public String getSummary() { return summary; }
    /** Casts allowed per battle, or -1 for unlimited. */
    public int getUsesPerBattle() { return usesPerBattle; }
    public boolean isUnlimited() { return usesPerBattle < 0; }
    public boolean hitsEveryOpponent() { return this == CHAIN_LIGHTNING; }

    /** The d20 roll needed to hit, or 0 when the spell cannot miss. */
    public int hitTarget(PlayerProgress caster, PlayerProgress target) {
        return switch (this) {
            case FIREBALL -> Math.max(2, Battle.hitTarget(caster, target) - FIREBALL_ACCURACY_BONUS);
            case MAGIC_MISSILE -> 0;
            case CHAIN_LIGHTNING -> Battle.hitTarget(caster, target);
        };
    }

    public int minDamage(PlayerProgress caster, PlayerProgress target) {
        return switch (this) {
            case FIREBALL -> Math.max(Battle.MIN_DAMAGE, caster.getAttack() - target.getDefense());
            case MAGIC_MISSILE -> Math.max(1, caster.getAttack() * 3 / 4);
            case CHAIN_LIGHTNING -> Math.max(Battle.MIN_DAMAGE, Battle.baseDamage(caster, target) / 2);
        };
    }

    public int maxDamage(PlayerProgress caster, PlayerProgress target) {
        if (this != FIREBALL) return minDamage(caster, target);
        return Math.max(minDamage(caster, target), caster.getAttack() * FIREBALL_MAX_MULTIPLIER - target.getDefense());
    }

    /** Damage before criticals and defending. Only Fireball varies; the others always deal the same amount. */
    public int rollDamage(PlayerProgress caster, PlayerProgress target) {
        int min = minDamage(caster, target);
        int max = maxDamage(caster, target);
        return min + (int) (Math.random() * (max - min + 1));
    }

    public String hitLabel() {
        return switch (this) {
            case FIREBALL -> "Easy: needs " + FIREBALL_ACCURACY_BONUS + " less";
            case MAGIC_MISSILE -> "Never misses";
            case CHAIN_LIGHTNING -> "Normal, each foe";
        };
    }

    public String damageLabel(PlayerProgress caster) {
        int attack = caster.getAttack();
        return switch (this) {
            case FIREBALL -> attack + "-" + attack * FIREBALL_MAX_MULTIPLIER + " minus defense";
            case MAGIC_MISSILE -> attack * 3 / 4 + ", ignores defense";
            case CHAIN_LIGHTNING -> "Half a normal hit, each";
        };
    }
}
