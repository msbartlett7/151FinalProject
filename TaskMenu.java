import java.util.Arrays;
import java.util.Comparator;
import java.util.Scanner;

/** Table-based console menus for viewing, choosing, and attempting tasks. */
public class TaskMenu {
    private static final int SAFE = 0;
    private static final int VARIABLE = 1;
    private static final int HIGH_RISK = 2;
    private static final String[] SECTION_LABELS = {
            "SAFE TASKS - guaranteed reward, one attempt each",
            "VARIABLE REWARD TASKS - every roll pays, can be completed twice",
            "HIGH RISK TASKS - fail and earn nothing, 3 tries to succeed once"
    };
    private static final String[] BOARD_COLUMNS = {"Status", "Task", "Reward", "Roll", "Uses", "Description"};
    private static final String[] CHOICE_COLUMNS = {"#", "Task", "Reward", "Roll", "Uses", "Description"};

    private final TaskBoard board;
    private final PlayerProgress progress;

    public TaskMenu(TaskBoard board, PlayerProgress progress) {
        if (board == null || progress == null) throw new IllegalArgumentException("board and progress are required");
        this.board = board;
        this.progress = progress;
    }

    /** Lists every task by section, including tasks with no attempts left. */
    public void showTasks() {
        MenuTable table = new MenuTable("TASK BOARD | Attempts used: " + board.getAttemptsUsed() + "/"
                + TaskBoard.REQUIRED_ATTEMPTS, BOARD_COLUMNS).alignRight(2);
        for (int section = SAFE; section <= HIGH_RISK; section++) {
            table.section(SECTION_LABELS[section]);
            for (Task task : board.getTasks()) {
                if (sectionOf(task) == section) addTaskRow(table, task.isCompleted() ? "DONE" : "OPEN", task);
            }
        }
        table.print();
    }

    /** Shows one numbered table of available tasks under section labels, then attempts the selection. */
    public void chooseTask(Scanner input) {
        if (board.isFinished()) {
            System.out.println("This character has already attempted " + TaskBoard.REQUIRED_ATTEMPTS + " tasks.");
            return;
        }
        Task[] options = availableTasks();
        MenuTable table = new MenuTable("CHOOSE A TASK | Attempts left: " + board.getAttemptsRemaining(), CHOICE_COLUMNS)
                .alignRight(0, 2);
        int currentSection = -1;
        for (int i = 0; i < options.length; i++) {
            if (sectionOf(options[i]) != currentSection) {
                currentSection = sectionOf(options[i]);
                table.section(SECTION_LABELS[currentSection]);
            }
            addTaskRow(table, String.valueOf(i + 1), options[i]);
        }
        table.section("OTHER").row("0", "Back");
        table.print();
        int selection = TheBaldingGate.readChoice(input, 0, options.length);
        if (selection != 0) attempt(options[selection - 1]);
    }

    private static void addTaskRow(MenuTable table, String firstCell, Task task) {
        table.row(firstCell, task.getTitle(), rewardCell(task), rollCell(task),
                task.getAttempts() + "/" + task.getMaxAttempts(), task.getDescription());
        if (task.isTiered()) table.note("      Payout by roll -> " + task.getPayoutSummary());
    }

    private void attempt(Task task) {
        TaskBoard.AttemptResult result = board.attemptTask(task.getId());
        if (!task.isGuaranteed()) {
            System.out.println("d20 roll: " + task.getLastRoll() + "."
                    + (task.isLastRollCritical() ? " CRITICAL WIN!" : ""));
        }
        if (result == TaskBoard.AttemptResult.SUCCESS) {
            progress.earnCurrency(task.getLastReward());
            System.out.println("Success: " + task.getTitle() + ". Earned " + task.getLastReward() + " currency.");
        } else {
            System.out.println("Failed: " + task.getTitle() + ". You needed " + task.getTargetRoll() + " or higher.");
        }
        if (board.isFinished()) System.out.println("All " + TaskBoard.REQUIRED_ATTEMPTS + " task attempts are used.");
    }

    private Task[] availableTasks() {
        Task[] available = board.getTasks().stream().filter(Task::canAttempt).toArray(Task[]::new);
        Arrays.sort(available, Comparator.comparingInt(TaskMenu::sectionOf));
        return available;
    }

    private static int sectionOf(Task task) {
        if (task.isGuaranteed()) return SAFE;
        return task.isTiered() ? VARIABLE : HIGH_RISK;
    }

    private static String rewardCell(Task task) {
        if (task.isGuaranteed()) return String.valueOf(task.getReward());
        if (task.isTiered()) return task.getTiers().get(0).reward() + "-" + task.getReward();
        return task.getReward() + " (crit " + task.getReward() * Task.CRITICAL_MULTIPLIER + ")";
    }

    private static String rollCell(Task task) {
        if (task.isGuaranteed()) return "none";
        return task.isTiered() ? "any" : task.getTargetRoll() + "+";
    }
}
