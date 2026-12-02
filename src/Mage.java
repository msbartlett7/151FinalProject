import java.util.List;

public class Mage extends CombatClass {
    public Mage() { super("Mage", "Fragile spellcaster with powerful attacks.", 75, 20, 4, 1); }

    /** Mages choose between three battle spells: Fireball, Magic Missile, and Chain Lightning. */
    @Override
    public List<Spell> getSpells() { return List.of(Spell.FIREBALL, Spell.MAGIC_MISSILE, Spell.CHAIN_LIGHTNING); }
}
