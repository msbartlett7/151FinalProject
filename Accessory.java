/** General gear any class can wear, such as rings, amulets, and cloaks. One is worn at a time. */
public class Accessory extends Gear {
    private final int attackBonus;
    private final int defenseBonus;
    private final int healthBonus;

    public Accessory(String name, int price, int attackBonus, int defenseBonus, int healthBonus) {
        super(name, price);
        if (attackBonus < 0 || defenseBonus < 0 || healthBonus < 0) throw new IllegalArgumentException("Bonuses cannot be negative");
        this.attackBonus = attackBonus;
        this.defenseBonus = defenseBonus;
        this.healthBonus = healthBonus;
    }

    public int getAttackBonus() { return attackBonus; }
    public int getDefenseBonus() { return defenseBonus; }
    public int getHealthBonus() { return healthBonus; }
}
