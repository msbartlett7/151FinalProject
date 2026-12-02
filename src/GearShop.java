import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

/** Table-based console shop where task currency buys, trades in, and returns gear. */
public class GearShop {
    private static final String[] COLUMNS = {"#", "Item", "Attack", "Defense", "Health", "Price", "Notes"};
    private static final String[] RETURN_COLUMNS = {"#", "Item", "Refund"};

    private final PlayerProgress player;
    private final String[] sectionLabels;
    private final Gear[][] sections;

    public GearShop(PlayerProgress player) {
        if (player == null) throw new IllegalArgumentException("player cannot be null");
        this.player = player;
        String className = player.getCombatClass().getName().toUpperCase();
        Weapon[] classWeapons = Arrays.stream(GearCatalog.CLASS_WEAPONS)
                .filter(item -> item.canEquip(player.getCombatClass()))
                .toArray(Weapon[]::new);
        ClassGear[] classGear = Arrays.stream(GearCatalog.CLASS_GEAR)
                .filter(item -> item.canEquip(player.getCombatClass()))
                .toArray(ClassGear[]::new);
        sectionLabels = new String[] {
                "MELEE WEAPONS",
                "FIREARMS",
                className + " WEAPONS",
                "ARMOR",
                "GENERAL GEAR - any class, wear one",
                className + " GEAR - wear one alongside your general gear",
                "POTIONS"
        };
        sections = new Gear[][] {GearCatalog.MELEE_WEAPONS, GearCatalog.FIREARMS, classWeapons,
                GearCatalog.ARMOR, GearCatalog.GENERAL_GEAR, classGear, GearCatalog.POTIONS};
    }

    /** Shows the catalog table until the player leaves the shop. */
    public void open(Scanner input) {
        Gear[] options = Arrays.stream(sections).flatMap(Arrays::stream).toArray(Gear[]::new);
        int returnOption = options.length + 1;
        while (true) {
            MenuTable table = new MenuTable("GEAR SHOP | Currency: " + player.getCurrency() + " | Inventory: "
                    + player.getInventorySize() + "/" + PlayerProgress.MAX_INVENTORY, COLUMNS).alignRight(0, 2, 3, 4, 5);
            table.note("Replacing equipped gear refunds the old item's price.");
            int number = 0;
            for (int section = 0; section < sections.length; section++) {
                table.section(sectionLabels[section]);
                for (Gear item : sections[section]) table.row(itemCells(++number, item));
            }
            table.section("OTHER")
                    .row(String.valueOf(returnOption), "Return an item", "", "", "", "", "Full refund")
                    .row("0", "Leave shop");
            table.print();
            int selection = TheBaldingGate.readChoice(input, 0, returnOption);
            if (selection == 0) return;
            if (selection == returnOption) returnItem(input);
            else buy(input, options[selection - 1]);
        }
    }

    private String[] itemCells(int number, Gear item) {
        int attack = 0, defense = 0, health = 0;
        List<String> notes = new ArrayList<>();
        if (item instanceof Weapon weapon) {
            attack = weapon.getAttackBonus();
            if (weapon.canCarryTwo()) notes.add("Can carry two");
        } else if (item instanceof Armor armor) {
            defense = armor.getDefenseBonus();
            health = armor.getHealthBonus();
        } else if (item instanceof Accessory accessory) {
            attack = accessory.getAttackBonus();
            defense = accessory.getDefenseBonus();
            health = accessory.getHealthBonus();
        } else if (item instanceof ClassGear gear) {
            attack = gear.getAttackBonus();
            defense = gear.getDefenseBonus();
            health = gear.getHealthBonus();
        } else {
            notes.add("Restores " + ((Potion) item).getHealing() + " HP");
        }
        String equipped = equippedTag(item);
        if (!equipped.isEmpty()) notes.add(equipped);
        return new String[] {String.valueOf(number), item.getName(), bonus(attack), bonus(defense), bonus(health),
                String.valueOf(item.getPrice()), String.join(", ", notes)};
    }

    private static String bonus(int value) { return value == 0 ? "" : "+" + value; }

    private void buy(Scanner input, Gear item) {
        int currencyBefore = player.getCurrency();
        PlayerProgress.PurchaseResult result;
        if (item instanceof Weapon weapon) {
            PlayerProgress.Hand hand = chooseHand(input, weapon);
            if (hand == null) return;
            result = player.purchaseWeapon(weapon, hand);
        } else if (item instanceof Armor armor) {
            result = player.purchaseArmor(armor);
        } else if (item instanceof Accessory accessory) {
            result = player.purchaseAccessory(accessory);
        } else if (item instanceof ClassGear classGear) {
            result = player.purchaseClassGear(classGear);
        } else {
            result = player.purchasePotion((Potion) item);
        }
        switch (result) {
            case PURCHASED -> reportPurchase(item, currencyBefore);
            case NOT_ENOUGH_CURRENCY -> System.out.println("Not enough currency for " + item.getName() + ".");
            case INVENTORY_FULL -> System.out.println("Your inventory is full ("
                    + PlayerProgress.MAX_INVENTORY + "/" + PlayerProgress.MAX_INVENTORY + "). Return an item first.");
            case ALREADY_EQUIPPED -> System.out.println(item.getName() + " is already equipped.");
            case CANNOT_USE -> System.out.println("You cannot use " + item.getName() + ".");
        }
    }

    /** Asks where a pairable weapon goes, or returns null when the player cancels. */
    private PlayerProgress.Hand chooseHand(Scanner input, Weapon item) {
        Weapon main = player.getWeapon();
        Weapon off = player.getOffHandWeapon();
        if (main == null || !main.canCarryTwo() || !item.canCarryTwo()) return PlayerProgress.Hand.MAIN;

        String[] labels = new String[2];
        PlayerProgress.Hand[] hands = new PlayerProgress.Hand[2];
        int count = 0;
        if (off == null) {
            labels[count] = "Carry as your second weapon";
            hands[count++] = PlayerProgress.Hand.OFF;
        }
        if (main != item) {
            labels[count] = "Replace " + main.getName();
            hands[count++] = PlayerProgress.Hand.MAIN;
        }
        if (off != null && off != item) {
            labels[count] = "Replace " + off.getName();
            hands[count++] = PlayerProgress.Hand.OFF;
        }
        if (count == 0) {
            System.out.println("You are already carrying two of " + item.getName() + ".");
            return null;
        }
        MenuTable.printMenu("Where does the " + item.getName() + " go?", Arrays.copyOf(labels, count), "Cancel");
        int selection = TheBaldingGate.readChoice(input, 0, count);
        return selection == 0 ? null : hands[selection - 1];
    }

    private void reportPurchase(Gear item, int currencyBefore) {
        int netCost = currencyBefore - player.getCurrency();
        int tradeIn = item.getPrice() - netCost;
        String payment = netCost > 0 ? "Paid " + netCost : netCost < 0 ? "Refunded " + -netCost : "Even trade";
        System.out.println("Bought " + item.getName() + (tradeIn > 0 ? " with a " + tradeIn + " trade-in" : "")
                + ". " + payment + ". Currency: " + player.getCurrency() + ".");
    }

    private void returnItem(Scanner input) {
        Gear[] items = player.getInventory().toArray(new Gear[0]);
        if (items.length == 0) {
            System.out.println("Your inventory is empty.");
            return;
        }
        MenuTable table = new MenuTable("RETURN AN ITEM", RETURN_COLUMNS).alignRight(0, 2);
        for (int i = 0; i < items.length; i++) {
            table.row(String.valueOf(i + 1), items[i].getName(), String.valueOf(items[i].getPrice()));
        }
        table.row("0", "Back").print();
        int selection = TheBaldingGate.readChoice(input, 0, items.length);
        if (selection == 0) return;
        int refund = player.returnItem(selection - 1);
        System.out.println("Returned " + items[selection - 1].getName() + ". Refunded " + refund
                + ". Currency: " + player.getCurrency() + ".");
    }

    private String equippedTag(Gear item) {
        boolean main = item == player.getWeapon();
        boolean off = item == player.getOffHandWeapon();
        if (main && off) return "EQUIPPED x2";
        return main || off || item == player.getArmor() || item == player.getAccessory()
                || item == player.getClassGear() ? "EQUIPPED" : "";
    }
}
