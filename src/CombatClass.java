import java.util.List;

/** Immutable starting profile for a playable combat class. */
public abstract class CombatClass {
    private final String name;
    private final String description;
    private final int health;
    private final int attack;
    private final int defense;
    private final int accuracy;

    /**
     * @param accuracy how much this class lowers the d20 roll its attacks need to hit; each point
     *                 adds 5% hit chance
     */
    protected CombatClass(String name, String description, int health, int attack, int defense, int accuracy) {
        if (accuracy < 0) throw new IllegalArgumentException("accuracy cannot be negative");
        this.name = name;
        this.description = description;
        this.health = health;
        this.attack = attack;
        this.defense = defense;
        this.accuracy = accuracy;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getHealth() { return health; }
    public int getAttack() { return attack; }
    public int getDefense() { return defense; }
    public int getAccuracy() { return accuracy; }

    /** Spells this class can cast in battle. Most classes have none. */
    public List<Spell> getSpells() { return List.of(); }
}
