import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

/**
 * Free-for-all battle. Everyone starts at full health, turn order comes from a d20 initiative roll,
 * and players attack, cast spells, defend, or drink potions until one is left standing.
 */
public class Battle {
    public static final int MIN_DAMAGE = 3;

    private enum Action {
        ATTACK("Attack"),
        CAST("Cast a spell"),
        DEFEND("Defend (take half damage until your next turn)"),
        POTION("Drink a potion");

        private final String label;

        Action(String label) { this.label = label; }
    }

    private static final Action[] FIGHTER_ACTIONS = {Action.ATTACK, Action.DEFEND, Action.POTION};
    private static final Action[] CASTER_ACTIONS = {Action.ATTACK, Action.CAST, Action.DEFEND, Action.POTION};
    private static final String[] STATUS_COLUMNS = {"Player", "Class", "Health", "Attack", "Defense", "Accuracy", "Potions", "Status"};
    private static final String[] TARGET_COLUMNS = {"#", "Target", "Health", "To hit", "Damage", "Notes"};
    private static final String[] SPELL_COLUMNS = {"#", "Spell", "Hit chance", "Damage", "Uses left", "Effect"};
    private static final String[] POTION_COLUMNS = {"#", "Potion", "Restores"};

    private final List<Player> players;
    private final Scanner input;
    private final Set<Player> defending = new HashSet<>();
    private final Map<Player, EnumMap<Spell, Integer>> spellUses = new HashMap<>();

    public Battle(List<Player> players, Scanner input) {
        if (players == null || players.size() < Match.MIN_PLAYERS) throw new IllegalArgumentException("A battle needs at least 2 players");
        if (input == null) throw new IllegalArgumentException("input is required");
        this.players = List.copyOf(players);
        this.input = input;
    }

    /**
     * The d20 roll needed to hit: 10, shifted by half the gap between defense and attack, lowered by
     * the attacker's class accuracy, and kept between 2 and 19.
     */
    static int hitTarget(PlayerProgress attacker, PlayerProgress defender) {
        int target = 10 + (defender.getDefense() - attacker.getAttack()) / 2 - attacker.getCombatClass().getAccuracy();
        return Math.max(2, Math.min(19, target));
    }

    /** Percent chance to hit when the given roll is needed. A natural 1 always misses; 0 means it cannot miss. */
    static int hitChance(int needed) {
        return needed == 0 ? 100 : (Task.DICE_SIDES + 1 - needed) * 100 / Task.DICE_SIDES;
    }

    static String hitLabel(int needed) {
        return needed == 0 ? "Always (100%)" : needed + "+ (" + hitChance(needed) + "%)";
    }

    /** Damage before criticals and defending: twice attack minus defense, never below the minimum. */
    static int baseDamage(PlayerProgress attacker, PlayerProgress defender) {
        return Math.max(MIN_DAMAGE, attacker.getAttack() * 2 - defender.getDefense());
    }

    /** A natural 20 doubles damage; a defending target takes half, but always at least 1. */
    static int finalDamage(int baseDamage, boolean critical, boolean targetDefending) {
        int damage = critical ? baseDamage * 2 : baseDamage;
        return targetDefending ? Math.max(1, damage / 2) : damage;
    }

    /** Runs the battle to the end and returns the last player standing. */
    public Player run() {
        for (Player player : players) {
            player.getProgress().heal(player.getProgress().getMaxHealth());
            EnumMap<Spell, Integer> uses = new EnumMap<>(Spell.class);
            for (Spell spell : player.getProgress().getCombatClass().getSpells()) uses.put(spell, spell.getUsesPerBattle());
            spellUses.put(player, uses);
        }
        List<Player> order = rollInitiative();
        int round = 1;
        while (livingCount() > 1) {
            System.out.println("\n========== BATTLE ROUND " + round + " ==========");
            for (Player player : order) {
                if (livingCount() <= 1) break;
                if (!player.isDefeated()) takeTurn(player);
            }
            round++;
        }
        Player winner = players.stream().filter(p -> !p.isDefeated()).findFirst().orElseThrow();
        System.out.println("\n" + winner.getName() + " wins the free-for-all!");
        return winner;
    }

    private List<Player> rollInitiative() {
        Map<Player, Integer> rolls = new HashMap<>();
        for (Player player : players) rolls.put(player, Task.rollD20());
        List<Player> order = new ArrayList<>(players);
        order.sort(Comparator.comparingInt((Player p) -> rolls.get(p)).reversed());
        MenuTable table = new MenuTable("INITIATIVE - highest roll goes first", "Turn", "Player", "d20 roll").alignRight(0, 2);
        for (int i = 0; i < order.size(); i++) {
            table.row(String.valueOf(i + 1), order.get(i).getName(), String.valueOf(rolls.get(order.get(i))));
        }
        table.print();
        System.out.println("Turn order: " + String.join(", ", order.stream().map(Player::getName).toList()));
        return order;
    }

    private void takeTurn(Player player) {
        defending.remove(player);
        printStatus(player.getName().toUpperCase() + "'S TURN");
        Action[] actions = spellUses.get(player).isEmpty() ? FIGHTER_ACTIONS : CASTER_ACTIONS;
        String[] labels = Arrays.stream(actions).map(action -> action.label).toArray(String[]::new);
        while (true) {
            MenuTable.printMenu(player.getName() + ", choose an action", labels, null);
            switch (actions[TheBaldingGate.readChoice(input, 1, actions.length) - 1]) {
                case ATTACK -> {
                    Player target = chooseTarget(player, null);
                    if (target != null) {
                        strike(player, target, null);
                        return;
                    }
                }
                case CAST -> {
                    if (castSpell(player)) return;
                }
                case DEFEND -> {
                    defending.add(player);
                    System.out.println(player.getName() + " takes a defensive stance. Damage is halved until their next turn.");
                    return;
                }
                case POTION -> {
                    if (drinkPotion(player)) return;
                }
            }
        }
    }

    private void printStatus(String title) {
        MenuTable table = new MenuTable(title, STATUS_COLUMNS).alignRight(2, 3, 4, 5, 6);
        for (Player player : players) {
            PlayerProgress progress = player.getProgress();
            String status = player.isDefeated() ? "KNOCKED OUT" : defending.contains(player) ? "Defending" : "Ready";
            table.row(player.getName(), progress.getCombatClass().getName(),
                    progress.getCurrentHealth() + "/" + progress.getMaxHealth(), String.valueOf(progress.getAttack()),
                    String.valueOf(progress.getDefense()), "+" + progress.getCombatClass().getAccuracy(),
                    String.valueOf(progress.getPotions().size()), status);
        }
        table.print();
    }

    /** Shows the caster's spellbook, then casts the chosen spell. Returns false if the player backs out. */
    private boolean castSpell(Player caster) {
        EnumMap<Spell, Integer> uses = spellUses.get(caster);
        Spell[] spells = uses.keySet().toArray(new Spell[0]);
        MenuTable table = new MenuTable(caster.getName().toUpperCase() + "'S SPELLBOOK", SPELL_COLUMNS).alignRight(0);
        for (int i = 0; i < spells.length; i++) {
            table.row(String.valueOf(i + 1), spells[i].getName(), spells[i].hitLabel(),
                    spells[i].damageLabel(caster.getProgress()), usesLabel(spells[i], uses.get(spells[i])), spells[i].getSummary());
        }
        table.row("0", "Back").print();
        int selection = TheBaldingGate.readChoice(input, 0, spells.length);
        if (selection == 0) return false;
        Spell spell = spells[selection - 1];
        if (uses.get(spell) == 0) {
            System.out.println("No uses of " + spell.getName() + " left this battle.");
            return false;
        }
        if (spell.hitsEveryOpponent()) {
            spendUse(caster, spell);
            System.out.println(caster.getName() + " casts " + spell.getName() + "! It arcs to every opponent.");
            for (Player target : opponentsOf(caster)) strike(caster, target, spell);
            return true;
        }
        Player target = chooseTarget(caster, spell);
        if (target == null) return false;
        spendUse(caster, spell);
        strike(caster, target, spell);
        return true;
    }

    private void spendUse(Player caster, Spell spell) {
        if (!spell.isUnlimited()) spellUses.get(caster).merge(spell, -1, Integer::sum);
    }

    private static String usesLabel(Spell spell, int left) {
        return spell.isUnlimited() ? "Unlimited" : left + "/" + spell.getUsesPerBattle();
    }

    private Player[] opponentsOf(Player player) {
        return players.stream().filter(p -> p != player && !p.isDefeated()).toArray(Player[]::new);
    }

    /** Lets the player pick a target. With a spell, the table shows that spell's odds and damage. */
    private Player chooseTarget(Player attacker, Spell spell) {
        Player[] targets = opponentsOf(attacker);
        String title = spell == null ? "ATTACK WHO?" : spell.getName().toUpperCase() + " - TARGET WHO?";
        MenuTable table = new MenuTable(title, TARGET_COLUMNS).alignRight(0, 2, 3, 4);
        PlayerProgress source = attacker.getProgress();
        for (int i = 0; i < targets.length; i++) {
            PlayerProgress target = targets[i].getProgress();
            int needed = spell == null ? hitTarget(source, target) : spell.hitTarget(source, target);
            String damage;
            if (spell == null) {
                damage = String.valueOf(baseDamage(source, target));
            } else {
                int min = spell.minDamage(source, target);
                int max = spell.maxDamage(source, target);
                damage = min == max ? String.valueOf(min) : min + "-" + max;
            }
            table.row(String.valueOf(i + 1), targets[i].getName(), target.getCurrentHealth() + "/" + target.getMaxHealth(),
                    hitLabel(needed), damage, defending.contains(targets[i]) ? "Defending: half damage" : "");
        }
        table.row("0", "Back").print();
        int selection = TheBaldingGate.readChoice(input, 0, targets.length);
        return selection == 0 ? null : targets[selection - 1];
    }

    /** Resolves one attack or spell against one target. A natural 1 misses and a natural 20 doubles damage. */
    private void strike(Player attacker, Player target, Spell spell) {
        PlayerProgress source = attacker.getProgress();
        PlayerProgress targetProgress = target.getProgress();
        String action = spell == null ? "attacks " : "casts " + spell.getName() + " at ";
        int needed = spell == null ? hitTarget(source, targetProgress) : spell.hitTarget(source, targetProgress);
        boolean critical = false;
        if (needed == 0) {
            System.out.println(attacker.getName() + " " + action + target.getName() + ". It cannot miss.");
        } else {
            int roll = Task.rollD20();
            System.out.println(attacker.getName() + " " + action + target.getName() + ": d20 roll " + roll + " (needs " + needed
                    + "+, " + hitChance(needed) + "% chance).");
            if (roll == 1) {
                System.out.println("Natural 1. It misses!");
                return;
            }
            critical = roll == Task.DICE_SIDES;
            if (!critical && roll < needed) {
                System.out.println("Miss!");
                return;
            }
        }
        int damage = spell == null ? baseDamage(source, targetProgress) : spell.rollDamage(source, targetProgress);
        if (spell != null && spell.minDamage(source, targetProgress) != spell.maxDamage(source, targetProgress)) {
            System.out.println(spell.getName() + " damage roll: " + damage + " (range " + spell.minDamage(source, targetProgress)
                    + "-" + spell.maxDamage(source, targetProgress) + ").");
        }
        if (critical) System.out.println("CRITICAL HIT! Double damage!");
        boolean targetDefending = defending.contains(target);
        if (targetDefending) System.out.println(target.getName() + " is defending and takes half damage.");
        int taken = targetProgress.takeDamage(finalDamage(damage, critical, targetDefending));
        System.out.println(target.getName() + " takes " + taken + " damage (" + targetProgress.getCurrentHealth()
                + "/" + targetProgress.getMaxHealth() + " HP).");
        if (target.isDefeated()) System.out.println(target.getName() + " is knocked out!");
    }

    private boolean drinkPotion(Player player) {
        List<Potion> potions = player.getProgress().getPotions();
        if (potions.isEmpty()) {
            System.out.println("You have no potions.");
            return false;
        }
        MenuTable table = new MenuTable("DRINK A POTION", POTION_COLUMNS).alignRight(0, 2);
        for (int i = 0; i < potions.size(); i++) {
            table.row(String.valueOf(i + 1), potions.get(i).getName(), potions.get(i).getHealing() + " HP");
        }
        table.row("0", "Back").print();
        int selection = TheBaldingGate.readChoice(input, 0, potions.size());
        if (selection == 0) return false;
        String name = potions.get(selection - 1).getName();
        int restored = player.getProgress().usePotion(selection - 1);
        System.out.println(player.getName() + " drinks a " + name + " and restores " + restored + " health ("
                + player.getProgress().getCurrentHealth() + "/" + player.getProgress().getMaxHealth() + " HP).");
        return true;
    }

    private long livingCount() {
        return players.stream().filter(p -> !p.isDefeated()).count();
    }
}
