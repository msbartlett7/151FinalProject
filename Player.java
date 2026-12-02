import java.util.regex.Pattern;

/** One rival in a match: a named character with their own wallet, gear, and task board. */
public class Player {
    public static final int MAX_NAME_LENGTH = 12;
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_-]{1," + MAX_NAME_LENGTH + "}");

    private final String name;
    private final PlayerProgress progress;
    private final TaskBoard tasks;

    public Player(String name, PlayerProgress progress, TaskBoard tasks) {
        if (!isValidName(name)) throw new IllegalArgumentException("Invalid player name: " + name);
        if (progress == null || tasks == null) throw new IllegalArgumentException("progress and tasks are required");
        this.name = name;
        this.progress = progress;
        this.tasks = tasks;
    }

    public static boolean isValidName(String name) {
        return name != null && VALID_NAME.matcher(name).matches();
    }

    public String getName() { return name; }
    public PlayerProgress getProgress() { return progress; }
    public TaskBoard getTasks() { return tasks; }
    public boolean isDefeated() { return progress.getCurrentHealth() == 0; }
}
