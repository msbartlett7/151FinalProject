/** Immutable starting profile for a playable combat class. */
public abstract class CombatClass {
    private final String name;
    private final String description;
    private final int health;
    private final int attack;
    private final int defense;
    private final int accuracy;
    private final int dodge;
    private final Ability ability;

    protected CombatClass(String name, String description, int health, int attack, int defense,
                         int accuracy, int dodge, Ability ability) {
        if (accuracy < 0 || accuracy > 100 || dodge < 0 || dodge > 100)
            throw new IllegalArgumentException("Accuracy and dodge must be between 0 and 100");
        if (ability == null) throw new IllegalArgumentException("ability cannot be null");
        this.name = name;
        this.description = description;
        this.health = health;
        this.attack = attack;
        this.defense = defense;
        this.accuracy = accuracy;
        this.dodge = dodge;
        this.ability = ability;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getHealth() { return health; }
    public int getAttack() { return attack; }
    public int getDefense() { return defense; }
    public int getAccuracy() { return accuracy; }
    public int getDodge() { return dodge; }
    public Ability getAbility() { return ability; }
}
