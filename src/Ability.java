import java.util.Random;

/** Base behavior for a class ability used during combat. */
public abstract class Ability {
    private final String name;
    private final String description;
    private final int bonusDamage;

    protected Ability(String name, String description, int bonusDamage) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("name cannot be blank");
        if (description == null) throw new IllegalArgumentException("description cannot be null");
        if (bonusDamage < 0) throw new IllegalArgumentException("bonusDamage cannot be negative");
        this.name = name;
        this.description = description;
        this.bonusDamage = bonusDamage;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public int getBonusDamage() { return bonusDamage; }

    /** Resolves this ability through the same accuracy, dodge, and defense rules as an attack. */
    public int use(PlayerProgress user, PlayerProgress target, Random random) {
        if (user == null || target == null) throw new IllegalArgumentException("user and target cannot be null");
        if (random == null) throw new IllegalArgumentException("random cannot be null");
        return user.resolveAttack(target, bonusDamage, random);
    }
}
