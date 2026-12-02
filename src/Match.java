import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A free-for-all match for 2 to 4 rival players. Players take turns attempting one task each until
 * everyone has attempted 5, then take turns shopping, then fight until one player is left standing.
 */
public class Match {
    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 4;

    public enum Phase { TASKS, SHOPPING, BATTLE, FINISHED }

    private final List<Player> players;
    private Phase phase = Phase.TASKS;
    private int turn;
    private Player winner;

    public Match(List<Player> players) {
        if (players == null || players.size() < MIN_PLAYERS || players.size() > MAX_PLAYERS) {
            throw new IllegalArgumentException("A match needs " + MIN_PLAYERS + " to " + MAX_PLAYERS + " players");
        }
        Set<String> names = new HashSet<>();
        for (Player player : players) {
            if (!names.add(player.getName().toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("Duplicate player name: " + player.getName());
            }
        }
        this.players = List.copyOf(players);
    }

    /** Rebuilds a saved match, rejecting turn and task counts that normal play could not produce. */
    static Match restore(List<Player> players, Phase phase, int turn, String winnerName) {
        Match match = new Match(players);
        if (phase == null || turn < 0 || turn >= players.size()) throw new IllegalArgumentException("Invalid turn");
        if (phase == Phase.TASKS) {
            int round = players.get(turn).getTasks().getAttemptsUsed();
            if (round >= TaskBoard.REQUIRED_ATTEMPTS) throw new IllegalArgumentException("Task phase is already over");
            for (int i = 0; i < players.size(); i++) {
                int expected = i < turn ? round + 1 : round;
                if (players.get(i).getTasks().getAttemptsUsed() != expected) {
                    throw new IllegalArgumentException("Task attempts do not match the turn order");
                }
            }
        } else {
            for (Player player : players) {
                if (!player.getTasks().isFinished()) throw new IllegalArgumentException("Tasks are not finished");
            }
            if (phase != Phase.SHOPPING && turn != 0) throw new IllegalArgumentException("Invalid turn");
        }
        if (phase == Phase.FINISHED) {
            match.winner = players.stream().filter(p -> p.getName().equals(winnerName)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Unknown winner"));
        } else if (!winnerName.isEmpty()) {
            throw new IllegalArgumentException("Winner set before the battle ended");
        }
        match.phase = phase;
        match.turn = turn;
        return match;
    }

    public List<Player> getPlayers() { return players; }
    public Phase getPhase() { return phase; }
    public int getTurn() { return turn; }
    public Player currentPlayer() { return players.get(turn); }
    public Player getWinner() { return winner; }

    /** The task round the current player is on, from 1 to 5. */
    public int getTaskRound() { return currentPlayer().getTasks().getAttemptsUsed() + 1; }

    /** Passes the turn after the current player attempts a task, moving to shopping after round 5. */
    public void endTaskTurn() {
        requirePhase(Phase.TASKS);
        turn++;
        if (turn == players.size()) {
            turn = 0;
            if (players.get(0).getTasks().isFinished()) phase = Phase.SHOPPING;
        }
    }

    /** Passes the turn after the current player finishes shopping, moving to battle after the last player. */
    public void endShoppingTurn() {
        requirePhase(Phase.SHOPPING);
        turn++;
        if (turn == players.size()) {
            turn = 0;
            phase = Phase.BATTLE;
        }
    }

    public void finish(Player battleWinner) {
        requirePhase(Phase.BATTLE);
        if (!players.contains(battleWinner)) throw new IllegalArgumentException("Winner is not in this match");
        winner = battleWinner;
        phase = Phase.FINISHED;
    }

    private void requirePhase(Phase expected) {
        if (phase != expected) throw new IllegalStateException("Match is in the " + phase + " phase");
    }
}
