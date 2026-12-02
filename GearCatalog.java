import java.util.HashMap;
import java.util.Map;

/** The game's 70 purchasable items, also used to look up gear when loading a save. */
public final class GearCatalog {
    static final Weapon[] MELEE_WEAPONS = {
            new Weapon("Rusty Dagger", 110, 1, true),
            new Weapon("Iron Shortsword", 250, 2, true),
            new Weapon("Hand Axe", 385, 3, true),
            new Weapon("Steel Rapier", 560, 4, true),
            new Weapon("Cavalry Saber", 765, 5, true),
            new Weapon("Hunting Spear", 360, 3),
            new Weapon("Steel Longsword", 630, 5),
            new Weapon("Heavy War Axe", 990, 7),
            new Weapon("Iron Warhammer", 1305, 9),
            new Weapon("Greatblade", 1620, 10)
    };

    static final Weapon[] FIREARMS = {
            new Weapon("Flintlock Pistol", 290, 2, true),
            new Weapon("Duelist Revolver", 575, 4, true),
            new Weapon("Repeating Pistol", 855, 6, true),
            new Weapon("Blunderbuss", 470, 4),
            new Weapon("Hunting Rifle", 685, 5),
            new Weapon("Scattergun", 1035, 7),
            new Weapon("Longshot Rifle", 1800, 11)
    };

    static final Weapon[] CLASS_WEAPONS = {
            new Weapon("Veteran's Broadsword", 470, 4, false, "Warrior"),
            new Weapon("Titan Cleaver", 1350, 11, false, "Warrior"),
            new Weapon("Ember Wand", 405, 4, true, "Mage"),
            new Weapon("Archmage Staff", 1395, 12, false, "Mage"),
            new Weapon("Rimefrost Pistol", 450, 4, true, "Frostmancer"),
            new Weapon("Glacier Carbine", 1305, 10, false, "Frostmancer"),
            new Weapon("Yew Shortbow", 425, 4, false, "Ranger"),
            new Weapon("Stormstring Longbow", 1260, 10, false, "Ranger"),
            new Weapon("Consecrated Mace", 450, 4, true, "Paladin"),
            new Weapon("Sunforged Warhammer", 1350, 10, false, "Paladin")
    };

    static final Armor[] ARMOR = {
            new Armor("Padded Tunic", 90, 1, 5),
            new Armor("Leather Vest", 225, 2, 10),
            new Armor("Studded Jerkin", 340, 3, 12),
            new Armor("Chain Shirt", 450, 4, 15),
            new Armor("Brigandine", 585, 5, 18),
            new Armor("Scale Hauberk", 720, 6, 20),
            new Armor("Banded Mail", 945, 7, 25),
            new Armor("Plate Cuirass", 1170, 8, 30),
            new Armor("Full Plate", 1485, 10, 38),
            new Armor("Gatewarden Plate", 1800, 11, 45)
    };

    /** Rings, amulets, and other wearables any class can use. */
    static final Accessory[] GENERAL_GEAR = {
            new Accessory("Traveler's Boots", 150, 0, 1, 5),
            new Accessory("Lucky Charm", 175, 1, 0, 5),
            new Accessory("Amulet of Health", 195, 0, 0, 30),
            new Accessory("Ring of Protection", 270, 0, 2, 5),
            new Accessory("Bracers of Defense", 410, 0, 3, 10),
            new Accessory("Gauntlets of Might", 425, 3, 0, 0),
            new Accessory("Cloak of Resistance", 560, 0, 4, 15),
            new Accessory("Heartstone Amulet", 565, 1, 2, 30),
            new Accessory("Pendant of Fury", 600, 4, 0, 5),
            new Accessory("Champion's Signet", 870, 3, 3, 15)
    };

    static final ClassGear[] CLASS_GEAR = {
            new ClassGear("Ironclad Gauntlets", 360, "Warrior", 2, 1, 5),
            new ClassGear("Tower Shield", 630, "Warrior", 1, 4, 10),
            new ClassGear("Warlord's Helm", 1080, "Warrior", 4, 3, 15),
            new ClassGear("Belt of Giant Strength", 1530, "Warrior", 8, 3, 20),
            new ClassGear("Apprentice Focus", 360, "Mage", 3, 0, 0),
            new ClassGear("Spellbook of Evocation", 630, "Mage", 5, 0, 5),
            new ClassGear("Archmage Orb", 1080, "Mage", 7, 1, 5),
            new ClassGear("Robe of the Archmagi", 1530, "Mage", 8, 4, 10),
            new ClassGear("Frostweave Gloves", 360, "Frostmancer", 3, 1, 0),
            new ClassGear("Frostbite Powder Horn", 630, "Frostmancer", 4, 1, 5),
            new ClassGear("Glacier Mantle", 1080, "Frostmancer", 6, 2, 5),
            new ClassGear("Crown of Endless Winter", 1530, "Frostmancer", 7, 4, 20),
            new ClassGear("Fletcher's Quiver", 360, "Ranger", 2, 1, 3),
            new ClassGear("Hawk Companion", 630, "Ranger", 4, 1, 5),
            new ClassGear("Trailwalker Cloak", 1080, "Ranger", 5, 2, 8),
            new ClassGear("Cloak of Elvenkind", 1530, "Ranger", 6, 5, 15),
            new ClassGear("Emberblessed Shield", 360, "Paladin", 1, 2, 8),
            new ClassGear("Holy Symbol of the Dawn", 630, "Paladin", 2, 2, 15),
            new ClassGear("Sunfire Aegis", 1080, "Paladin", 3, 5, 20),
            new ClassGear("Blessed Reliquary", 1530, "Paladin", 4, 6, 30)
    };

    static final Potion[] POTIONS = {
            new Potion("Minor Healing Potion", 45, 20),
            new Potion("Healing Potion", 110, 45),
            new Potion("Greater Healing Potion", 235, 90)
    };

    private static final Map<String, Gear> BY_NAME = new HashMap<>();

    static {
        register(MELEE_WEAPONS);
        register(FIREARMS);
        register(CLASS_WEAPONS);
        register(ARMOR);
        register(GENERAL_GEAR);
        register(CLASS_GEAR);
        register(POTIONS);
    }

    private GearCatalog() { }

    private static void register(Gear[] items) {
        for (Gear item : items) {
            if (BY_NAME.putIfAbsent(item.getName(), item) != null) {
                throw new IllegalStateException("Duplicate gear name: " + item.getName());
            }
        }
    }

    public static int size() { return BY_NAME.size(); }

    /** Finds an item by exact name and type, throwing when it does not exist. */
    public static <T extends Gear> T find(String name, Class<T> type) {
        Gear item = BY_NAME.get(name);
        if (!type.isInstance(item)) throw new IllegalArgumentException("Unknown " + type.getSimpleName() + ": " + name);
        return type.cast(item);
    }
}
