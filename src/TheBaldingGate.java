import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Console entry point for a 2 to 4 player hot-seat free-for-all. Rivals take turns on town tasks,
 * spend their earnings on gear, then battle until one is left standing. Matches can be saved.
 */
public class TheBaldingGate {
    static final List<CombatClass> CLASSES = List.of(
            new Warrior(), new Mage(), new Frostmancer(), new Ranger(), new Paladin());
    private static final String[] START_OPTIONS = {"New match", "Load match"};
    private static final String[] PLAYER_COUNT_OPTIONS = {"Two players", "Three players", "Four players"};
    private static final String[] TASK_TURN_OPTIONS = {"View task board", "Attempt a task", "View character", "Save match"};
    private static final String[] SHOP_TURN_OPTIONS = {"Open gear shop", "View character", "Save match", "Done shopping"};
    private static final String[] EXIT_OPTIONS = {"Save and quit", "Quit without saving"};
    private static final String[] OVERWRITE_OPTIONS = {"Yes, overwrite it"};
    private static final String[] CLASS_COLUMNS = {"#", "Class", "Health", "Attack", "Defense", "Accuracy", "Description"};
    private static final String[] RESULT_COLUMNS = {"Player", "Class", "Health", "Result"};

    private final Scanner input;
    private final SaveManager saves;
    private Match match;
    private int activeSlot;
    private String savedText;
    private TheBaldingGate(Scanner input, SaveManager saves) {
        this.input = input;
        this.saves = saves;
    }

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            new TheBaldingGate(input, new SaveManager(Path.of("saves"))).run();
        }
    }

    private void run() {
        if (!chooseMatch()) return;
        while (true) {
            switch (match.getPhase()) {
                case TASKS -> { if (!taskTurn()) return; }
                case SHOPPING -> { if (!shoppingTurn()) return; }
                case BATTLE -> { runBattle(); return; }
                case FINISHED -> { return; }
            }
        }
    }

    private boolean chooseMatch() {
        while (true) {
            MenuTable.printMenu("THE BALDING GATE | Free-for-all for " + Match.MIN_PLAYERS + "-" + Match.MAX_PLAYERS
                    + " players", START_OPTIONS, "Exit");
            int choice = readChoice(input, 0, START_OPTIONS.length);
            if (choice == 0) return false;
            if (choice == 1) {
                createMatch();
                return true;
            }
            if (loadMatch()) return true;
        }
    }

    private void createMatch() {
        MenuTable countMenu = new MenuTable("HOW MANY PLAYERS?", "#", "Option").alignRight(0).hideHeader();
        for (int count = Match.MIN_PLAYERS; count <= Match.MAX_PLAYERS; count++) {
            countMenu.row(String.valueOf(count), PLAYER_COUNT_OPTIONS[count - Match.MIN_PLAYERS]);
        }
        countMenu.print();
        int count = readChoice(input, Match.MIN_PLAYERS, Match.MAX_PLAYERS);
        List<Player> players = new ArrayList<>();
        for (int number = 1; number <= count; number++) {
            String name = readName(number, players);
            MenuTable classTable = new MenuTable(name + ", choose your class", CLASS_COLUMNS).alignRight(0, 2, 3, 4, 5);
            for (int i = 0; i < CLASSES.size(); i++) {
                CombatClass option = CLASSES.get(i);
                classTable.row(String.valueOf(i + 1), option.getName(), String.valueOf(option.getHealth()),
                        String.valueOf(option.getAttack()), String.valueOf(option.getDefense()),
                        "+" + option.getAccuracy(), option.getDescription());
            }
            classTable.note("Accuracy lowers the d20 roll your attacks need. Each point is +5% to hit.");
            classTable.print();
            CombatClass playerClass = CLASSES.get(readChoice(input, 1, CLASSES.size()) - 1);
            players.add(new Player(name, new PlayerProgress(playerClass), new TaskBoard()));
            System.out.println(name + " is a " + playerClass.getName() + ".");
        }
        match = new Match(players);
        activeSlot = 0;
        savedText = null;
        new MenuTable("HOW A MATCH WORKS", "Step", "What happens").alignRight(0)
                .row("1", "Players take turns attempting " + TaskBoard.REQUIRED_ATTEMPTS + " town tasks, one per turn")
                .row("2", "Each player spends their earnings in the gear shop")
                .row("3", "Free-for-all battle: the last one standing wins")
                .note("Every character starts with " + PlayerProgress.STARTING_CURRENCY + " currency.")
                .note("A natural 20 is a critical win on tasks and in battle.")
                .print();
    }

    private String readName(int number, List<Player> players) {
        while (true) {
            System.out.print("Player " + number + ", enter your name (letters and numbers, up to "
                    + Player.MAX_NAME_LENGTH + "): ");
            String name = input.next();
            if (!Player.isValidName(name)) {
                System.out.println("Use 1-" + Player.MAX_NAME_LENGTH + " letters, numbers, - or _.");
            } else if (players.stream().anyMatch(p -> p.getName().equalsIgnoreCase(name))) {
                System.out.println("That name is taken.");
            } else {
                return name;
            }
        }
    }

    private boolean taskTurn() {
        Player player = match.currentPlayer();
        banner(player.getName() + "'s turn | Task round " + match.getTaskRound() + "/" + TaskBoard.REQUIRED_ATTEMPTS);
        TaskMenu taskMenu = new TaskMenu(player.getTasks(), player.getProgress());
        while (true) {
            MenuTable.printMenu(player.getName() + " the " + player.getProgress().getCombatClass().getName()
                    + " | Currency: " + player.getProgress().getCurrency(), TASK_TURN_OPTIONS, "Quit game");
            int action = readChoice(input, 0, TASK_TURN_OPTIONS.length);
            if (action == 0) {
                if (confirmExit()) return false;
            } else if (action == 1) {
                taskMenu.showTasks();
            } else if (action == 2) {
                int attemptsBefore = player.getTasks().getAttemptsUsed();
                taskMenu.chooseTask(input);
                if (player.getTasks().getAttemptsUsed() != attemptsBefore) {
                    match.endTaskTurn();
                    // Saved matches keep every roll, so reloading cannot undo a failed task.
                    autosave();
                    return true;
                }
            } else if (action == 3) {
                showCharacter(player);
            } else {
                saveMatch();
            }
        }
    }

    private boolean shoppingTurn() {
        Player player = match.currentPlayer();
        banner(player.getName() + "'s turn | Shopping " + (match.getTurn() + 1) + "/" + match.getPlayers().size());
        GearShop gearShop = new GearShop(player.getProgress());
        while (true) {
            MenuTable.printMenu(player.getName() + " | Currency: " + player.getProgress().getCurrency()
                    + " | Inventory: " + player.getProgress().getInventorySize() + "/" + PlayerProgress.MAX_INVENTORY,
                    SHOP_TURN_OPTIONS, "Quit game");
            int action = readChoice(input, 0, SHOP_TURN_OPTIONS.length);
            if (action == 0) {
                if (confirmExit()) return false;
            } else if (action == 1) {
                gearShop.open(input);
            } else if (action == 2) {
                showCharacter(player);
            } else if (action == 3) {
                saveMatch();
            } else {
                match.endShoppingTurn();
                autosave();
                return true;
            }
        }
    }

    private void runBattle() {
        banner("FREE-FOR-ALL BATTLE");
        System.out.println("Every player is on their own. Last one standing wins!");
        Player winner = new Battle(match.getPlayers(), input).run();
        match.finish(winner);
        autosave();
        printResults();
    }

    private void printResults() {
        MenuTable table = new MenuTable("FINAL STANDINGS | Winner: " + match.getWinner().getName(), RESULT_COLUMNS)
                .alignRight(2);
        for (Player player : match.getPlayers()) {
            PlayerProgress progress = player.getProgress();
            table.row(player.getName(), progress.getCombatClass().getName(),
                    progress.getCurrentHealth() + "/" + progress.getMaxHealth(),
                    player == match.getWinner() ? "WINNER" : "Knocked out");
        }
        table.print();
    }

    private boolean loadMatch() {
        printSlots("LOAD MATCH");
        int slot = readChoice(input, 0, SaveManager.SLOT_COUNT);
        if (slot == 0) return false;
        if (!saves.exists(slot)) {
            System.out.println("Slot " + slot + " is empty.");
            return false;
        }
        try {
            Match loaded = saves.load(slot);
            if (loaded.getPhase() == Match.Phase.FINISHED) {
                match = loaded;
                System.out.println("That match is over.");
                printResults();
                return false;
            }
            match = loaded;
            activeSlot = slot;
            savedText = SaveManager.toText(match);
            System.out.println("Loaded the match from slot " + slot + ".");
            return true;
        } catch (IOException e) {
            System.out.println("Could not load slot " + slot + ": " + e.getMessage());
            return false;
        }
    }

    private boolean saveMatch() {
        printSlots("SAVE MATCH");
        int slot = readChoice(input, 0, SaveManager.SLOT_COUNT);
        if (slot == 0) return false;
        if (slot != activeSlot && saves.exists(slot)) {
            MenuTable.printMenu("Overwrite slot " + slot + "? It holds: " + saves.describe(slot), OVERWRITE_OPTIONS, "No");
            if (readChoice(input, 0, OVERWRITE_OPTIONS.length) == 0) return false;
        }
        return writeSave(slot);
    }

    private void autosave() {
        if (activeSlot != 0) writeSave(activeSlot);
    }

    private boolean writeSave(int slot) {
        try {
            saves.save(slot, match);
            activeSlot = slot;
            savedText = SaveManager.toText(match);
            System.out.println("Saved to slot " + slot + ".");
            return true;
        } catch (IOException e) {
            System.out.println("Could not save to slot " + slot + ": " + e.getMessage());
            return false;
        }
    }

    private boolean confirmExit() {
        if (SaveManager.toText(match).equals(savedText)) return true;
        MenuTable.printMenu("The match has unsaved progress", EXIT_OPTIONS, "Keep playing");
        int choice = readChoice(input, 0, EXIT_OPTIONS.length);
        if (choice == 0) return false;
        if (choice == 2) return true;
        return activeSlot != 0 ? writeSave(activeSlot) : saveMatch();
    }

    private void showCharacter(Player player) {
        PlayerProgress progress = player.getProgress();
        String weapons = gearName(progress.getWeapon())
                + (progress.getOffHandWeapon() == null ? "" : " + " + progress.getOffHandWeapon().getName());
        String potions = progress.getPotions().isEmpty() ? "None"
                : String.join(", ", progress.getPotions().stream().map(Gear::getName).toList());
        new MenuTable(player.getName() + " the " + progress.getCombatClass().getName(), "Stat", "Value").hideHeader()
                .section("STATS")
                .row("Health", progress.getCurrentHealth() + "/" + progress.getMaxHealth())
                .row("Attack", String.valueOf(progress.getAttack()))
                .row("Defense", String.valueOf(progress.getDefense()))
                .row("Accuracy", "+" + progress.getCombatClass().getAccuracy() + " (+"
                        + progress.getCombatClass().getAccuracy() * 5 + "% to hit)")
                .row("Currency", String.valueOf(progress.getCurrency()))
                .section("GEAR | Inventory " + progress.getInventorySize() + "/" + PlayerProgress.MAX_INVENTORY)
                .row("Weapons", weapons)
                .row("Armor", gearName(progress.getArmor()))
                .row("General gear", gearName(progress.getAccessory()))
                .row("Class gear", gearName(progress.getClassGear()))
                .row("Potions", potions)
                .print();
    }

    private void printSlots(String title) {
        MenuTable table = new MenuTable(title, "#", "Save slot").alignRight(0).hideHeader();
        for (int slot = 1; slot <= SaveManager.SLOT_COUNT; slot++) {
            table.row(String.valueOf(slot), saves.describe(slot) + (slot == activeSlot ? " [CURRENT]" : ""));
        }
        table.row("0", "Back").print();
    }

    private static void banner(String text) {
        System.out.println("\n========================================");
        System.out.println(text);
        System.out.println("========================================");
    }

    private static String gearName(Gear item) {
        return item == null ? "None" : item.getName();
    }

    static int readChoice(Scanner input, int min, int max) {
        while (true) {
            System.out.printf("Choose %d-%d: ", min, max);
            if (input.hasNextInt()) {
                int value = input.nextInt();
                if (value >= min && value <= max) return value;
            } else input.next();
            System.out.println("Enter a number in range.");
        }
    }
}
