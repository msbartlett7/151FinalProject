import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Reads and writes whole matches as plain-text files in numbered save slots. */
public class SaveManager {
    public static final int SLOT_COUNT = 3;
    static final String OLD_SAVE_MESSAGE = "This save is from the single-player version and cannot be loaded.";
    private static final int SAVE_VERSION = 2;
    private static final String POTION_SEPARATOR = "|";

    private final Path directory;

    public SaveManager(Path directory) {
        if (directory == null) throw new IllegalArgumentException("directory cannot be null");
        this.directory = directory;
    }

    public Path pathFor(int slot) {
        if (slot < 1 || slot > SLOT_COUNT) throw new IllegalArgumentException("Unknown save slot: " + slot);
        return directory.resolve("slot" + slot + ".txt");
    }

    public boolean exists(int slot) { return Files.isRegularFile(pathFor(slot)); }

    /** Writes to a temporary file first so a failed save cannot damage the existing one. */
    public void save(int slot, Match match) throws IOException {
        Path target = pathFor(slot);
        Files.createDirectories(directory);
        Path temp = directory.resolve("slot" + slot + ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write(toText(match));
            }
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** Loads a slot, throwing IOException when the file is missing, unreadable, outdated, or invalid. */
    public Match load(int slot) throws IOException {
        Map<String, String> values = readValues(pathFor(slot));
        if ("1".equals(values.get("version"))) throw new IOException(OLD_SAVE_MESSAGE);
        try {
            return parse(values);
        } catch (IllegalArgumentException e) {
            throw new IOException("Save file is damaged: " + e.getMessage(), e);
        }
    }

    /** Returns a one-line summary of a slot for menus. */
    public String describe(int slot) {
        if (!exists(slot)) return "Empty";
        try {
            Match match = load(slot);
            String names = match.getPlayers().stream()
                    .map(p -> p.getName() + " (" + p.getProgress().getCombatClass().getName() + ")")
                    .collect(Collectors.joining(", "));
            return names + " | " + status(match);
        } catch (IOException e) {
            return OLD_SAVE_MESSAGE.equals(e.getMessage()) ? "Old single-player save" : "Damaged save";
        }
    }

    private static String status(Match match) {
        return switch (match.getPhase()) {
            case TASKS -> "Task round " + match.getTaskRound() + "/" + TaskBoard.REQUIRED_ATTEMPTS;
            case SHOPPING -> "Shopping";
            case BATTLE -> "Ready for battle";
            case FINISHED -> "Winner: " + match.getWinner().getName();
        };
    }

    /** Builds the exact text stored in a save file. */
    public static String toText(Match match) {
        StringBuilder text = new StringBuilder();
        appendLine(text, "version", String.valueOf(SAVE_VERSION));
        appendLine(text, "phase", match.getPhase().name());
        appendLine(text, "turn", String.valueOf(match.getTurn()));
        appendLine(text, "winner", match.getWinner() == null ? "" : match.getWinner().getName());
        appendLine(text, "players", String.valueOf(match.getPlayers().size()));
        for (int i = 0; i < match.getPlayers().size(); i++) {
            appendPlayer(text, "player." + (i + 1) + ".", match.getPlayers().get(i));
        }
        return text.toString();
    }

    private static void appendPlayer(StringBuilder text, String prefix, Player player) {
        PlayerProgress progress = player.getProgress();
        appendLine(text, prefix + "name", player.getName());
        appendLine(text, prefix + "class", progress.getCombatClass().getName());
        appendLine(text, prefix + "currency", String.valueOf(progress.getCurrency()));
        appendLine(text, prefix + "health", String.valueOf(progress.getCurrentHealth()));
        appendLine(text, prefix + "weapon", nameOf(progress.getWeapon()));
        appendLine(text, prefix + "offhand", nameOf(progress.getOffHandWeapon()));
        appendLine(text, prefix + "armor", nameOf(progress.getArmor()));
        appendLine(text, prefix + "accessory", nameOf(progress.getAccessory()));
        appendLine(text, prefix + "classgear", nameOf(progress.getClassGear()));
        appendLine(text, prefix + "potions", progress.getPotions().stream().map(Gear::getName)
                .collect(Collectors.joining(POTION_SEPARATOR)));
        for (Task task : player.getTasks().getTasks()) {
            appendLine(text, prefix + "task." + task.getId(), task.getAttempts() + "/" + task.getSuccesses());
        }
    }

    private static void appendLine(StringBuilder text, String key, String value) {
        text.append(key).append('=').append(value).append('\n');
    }

    private static String nameOf(Gear item) { return item == null ? "" : item.getName(); }

    private static Map<String, String> readValues(Path file) throws IOException {
        Map<String, String> values = new LinkedHashMap<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                int separator = line.indexOf('=');
                if (separator < 1 || values.putIfAbsent(line.substring(0, separator), line.substring(separator + 1)) != null) {
                    throw new IOException("Save file is damaged: bad line");
                }
            }
        }
        return values;
    }

    private static Match parse(Map<String, String> values) {
        if (!String.valueOf(SAVE_VERSION).equals(required(values, "version"))) {
            throw new IllegalArgumentException("unsupported version");
        }
        int count = Integer.parseInt(required(values, "players"));
        if (count < Match.MIN_PLAYERS || count > Match.MAX_PLAYERS) throw new IllegalArgumentException("bad player count");
        List<Player> players = new ArrayList<>();
        for (int i = 1; i <= count; i++) players.add(parsePlayer(values, "player." + i + "."));
        Match.Phase phase = Match.Phase.valueOf(required(values, "phase"));
        return Match.restore(players, phase, Integer.parseInt(required(values, "turn")), required(values, "winner"));
    }

    private static Player parsePlayer(Map<String, String> values, String prefix) {
        String className = required(values, prefix + "class");
        CombatClass combatClass = TheBaldingGate.CLASSES.stream()
                .filter(candidate -> candidate.getName().equals(className))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("unknown class"));

        PlayerProgress progress = new PlayerProgress(combatClass, Integer.parseInt(required(values, prefix + "currency")));
        List<Potion> potions = new ArrayList<>();
        String potionNames = required(values, prefix + "potions");
        if (!potionNames.isEmpty()) {
            for (String name : potionNames.split("\\" + POTION_SEPARATOR, -1)) {
                potions.add(GearCatalog.find(name, Potion.class));
            }
        }
        progress.restoreGear(Integer.parseInt(required(values, prefix + "health")),
                optionalGear(values, prefix + "weapon", Weapon.class),
                optionalGear(values, prefix + "offhand", Weapon.class),
                optionalGear(values, prefix + "armor", Armor.class),
                accessoryOf(values, prefix + "accessory"),
                optionalGear(values, prefix + "classgear", ClassGear.class),
                potions);

        TaskBoard tasks = new TaskBoard();
        int taskCount = tasks.getTasks().size();
        int[] attempts = new int[taskCount];
        int[] successes = new int[taskCount];
        for (int i = 0; i < taskCount; i++) {
            String[] parts = required(values, prefix + "task." + (i + 1)).split("/", -1);
            if (parts.length != 2) throw new IllegalArgumentException("bad task entry");
            attempts[i] = Integer.parseInt(parts[0]);
            successes[i] = Integer.parseInt(parts[1]);
        }
        tasks.restore(attempts, successes);
        return new Player(required(values, prefix + "name"), progress, tasks);
    }

    private static String required(Map<String, String> values, String key) {
        String value = values.get(key);
        if (value == null) throw new IllegalArgumentException("missing " + key);
        return value;
    }

    /** Saves made before general gear existed have no accessory line, which means none is worn. */
    private static Accessory accessoryOf(Map<String, String> values, String key) {
        String name = values.getOrDefault(key, "");
        return name.isEmpty() ? null : GearCatalog.find(name, Accessory.class);
    }

    private static <T extends Gear> T optionalGear(Map<String, String> values, String key, Class<T> type) {
        String name = required(values, key);
        return name.isEmpty() ? null : GearCatalog.find(name, type);
    }
}
