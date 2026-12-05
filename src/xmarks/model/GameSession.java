package xmarks.model;

import xmarks.util.GameTimer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

/**
 * One play-through: the board, the mistake counter (0/3 on the game screen), the timer,
 * undo history and pencil notes. The UI reads state from here and changes it only through
 * enter, erase, undo and applySolution.
 *
 * The session never calls the solver. The caller runs BitmaskSolver and hands the answer
 * to applySolution, which keeps the model package free of any dependency on the solver.
 */
public final class GameSession {
    public static final int MAX_MISTAKES = 3;

    // Score for a won game: start from the base, lose points for time and for each mistake.
    private static final int SCORE_BASE = 100_000;
    private static final int SCORE_PER_SECOND = 100;
    private static final int SCORE_PER_MISTAKE = 5_000;

    public enum Status { PLAYING, WON, LOST, SOLVED_BY_PROGRAM }

    /**
     * One undoable step. For an entry, ownNotes is the cell's pencil mask before the digit went in
     * and removedNotes lists the other cells that lost their note for that digit, so undo can put
     * them back. joinsPrevious chains the moves of one multi-cell erase into a single undo.
     */
    private record Move(int r, int c, int previous, int next, int ownNotes,
                        List<int[]> removedNotes, boolean joinsPrevious) {}

    private final Board board;
    private final GameTimer timer = new GameTimer();
    private final Deque<Move> history = new ArrayDeque<>();
    private final int[][] notes = new int[Board.SIZE][Board.SIZE]; // bit (d - 1) set = note for d
    private int mistakes;
    private boolean notesMode;
    private Status status = Status.PLAYING;
    private Consumer<GameSession> onChange = s -> {};

    public GameSession(Board board) {
        this.board = board;
    }

    /** Rebuilds a session from a save file. Saves are only written while a game is in progress. */
    public static GameSession restore(Board board, int mistakes, long seconds) {
        GameSession s = new GameSession(board);
        s.mistakes = Math.max(0, Math.min(mistakes, MAX_MISTAKES - 1));
        s.timer.setElapsedSeconds(seconds);
        return s;
    }

    /**
     * Puts saved pencil notes back. masks[r][c] has bit (d - 1) set for note d. Notes on filled
     * cells and values outside 0..511 are ignored, so a hand-edited file cannot do harm.
     */
    public void restoreNotes(int[][] masks) {
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                int m = masks[r][c];
                if (m > 0 && m <= 0x1FF && board.get(r, c) == 0) notes[r][c] = m;
            }
        }
    }

    /** Called after every action. SaveManager.save is wired here by the launcher. */
    public void setOnChange(Consumer<GameSession> listener) {
        this.onChange = listener == null ? s -> {} : listener;
    }

    // ----- actions -----

    public MoveResult enter(int r, int c, int d) {
        if (status != Status.PLAYING) return MoveResult.over();

        if (notesMode) {
            if (board.get(r, c) == 0 && !board.isGiven(r, c)) {
                notes[r][c] ^= 1 << (d - 1);
                onChange.accept(this);
            }
            return MoveResult.ok();
        }

        int previous = board.get(r, c);
        MoveResult result = board.place(r, c, d);

        if (result.accepted()) {
            if (previous != d) {
                int own = notes[r][c];
                notes[r][c] = 0;
                List<int[]> removed = clearPeerNotes(r, c, d);
                history.push(new Move(r, c, previous, d, own, removed, false));
            }
            if (board.isComplete()) finish(Status.WON);
        } else if (result.rule() != null) {
            mistakes++;
            if (mistakes >= MAX_MISTAKES) finish(Status.LOST);
        }
        onChange.accept(this);
        return result;
    }

    /** Empties a cell, or wipes its pencil notes when it is already empty. */
    public boolean erase(int r, int c) {
        return erase(List.of(new int[] {r, c}));
    }

    /**
     * Erases several cells at once. Undo brings all the erased digits back in one step.
     * A cell that is already empty has its pencil notes wiped instead.
     */
    public boolean erase(List<int[]> cells) {
        if (status != Status.PLAYING) return false;
        boolean changed = false, firstMove = true;
        for (int[] cell : cells) {
            int r = cell[0], c = cell[1];
            int previous = board.get(r, c);
            if (board.clear(r, c)) {
                history.push(new Move(r, c, previous, 0, 0, List.of(), !firstMove));
                firstMove = false;
                changed = true;
            } else if (previous == 0 && notes[r][c] != 0) {
                notes[r][c] = 0;
                changed = true;
            }
        }
        if (changed) onChange.accept(this);
        return changed;
    }

    /**
     * Pencil-mode entry for several cells. When every empty target already carries the note it is
     * removed from all of them, otherwise it is added to all of them, so the same key press
     * behaves the same way no matter how many cells are selected.
     */
    public boolean enterNotes(List<int[]> cells, int d) {
        if (status != Status.PLAYING || !notesMode) return false;
        int bit = 1 << (d - 1);
        List<int[]> targets = new ArrayList<>();
        boolean allHave = true;
        for (int[] cell : cells) {
            if (board.get(cell[0], cell[1]) != 0 || board.isGiven(cell[0], cell[1])) continue;
            targets.add(cell);
            if ((notes[cell[0]][cell[1]] & bit) == 0) allHave = false;
        }
        if (targets.isEmpty()) return false;
        for (int[] cell : targets) {
            if (allHave) notes[cell[0]][cell[1]] &= ~bit;
            else notes[cell[0]][cell[1]] |= bit;
        }
        onChange.accept(this);
        return true;
    }

    /** Removes the note for digit d from every cell that shares a row, column, box or diagonal with (r, c). */
    private List<int[]> clearPeerNotes(int r, int c, int d) {
        int bit = 1 << (d - 1);
        List<int[]> removed = new ArrayList<>();
        for (int i = 0; i < Board.SIZE; i++) {
            for (int j = 0; j < Board.SIZE; j++) {
                if (Board.arePeers(r, c, i, j) && (notes[i][j] & bit) != 0) {
                    notes[i][j] &= ~bit;
                    removed.add(new int[] {i, j});
                }
            }
        }
        return removed;
    }

    /**
     * Reverses the latest entry or erase (a multi-cell erase counts as one). Mistakes stay counted.
     * Moves are undone in reverse order, so the earlier state was legal when it was made and
     * place() accepts it again. Notes that the entry wiped out are restored too.
     */
    public boolean undo() {
        if (status != Status.PLAYING || history.isEmpty()) return false;
        Move m;
        do {
            m = history.pop();
            if (m.previous() == 0) board.clear(m.r(), m.c());
            else board.place(m.r(), m.c(), m.previous());
            if (m.next() != 0) restoreNotes(m);
        } while (m.joinsPrevious() && !history.isEmpty());
        onChange.accept(this);
        return true;
    }

    private void restoreNotes(Move m) {
        if (m.previous() == 0) notes[m.r()][m.c()] = m.ownNotes();
        int bit = 1 << (m.next() - 1);
        for (int[] cell : m.removedNotes()) {
            if (board.get(cell[0], cell[1]) == 0) notes[cell[0]][cell[1]] |= bit;
        }
    }

    /**
     * Starts the puzzle over: the player's digits, notes, undo history, mistakes and clock are
     * cleared and only the given digits remain. The timer keeps running if it was running.
     */
    public void reset() {
        if (status != Status.PLAYING) return;
        board.clearEntries();
        for (int[] row : notes) java.util.Arrays.fill(row, 0);
        history.clear();
        mistakes = 0;
        boolean wasRunning = timer.isRunning();
        timer.reset();
        if (wasRunning) timer.start();
        onChange.accept(this);
    }

    /** Accepts a grid produced by the solver. Ends the game without a win. */
    public void applySolution(int[][] grid) {
        if (status != Status.PLAYING) return;
        board.load(grid);
        history.clear();
        finish(Status.SOLVED_BY_PROGRAM);
        onChange.accept(this);
    }

    // ----- timer and notes -----

    public void start() {
        if (status == Status.PLAYING) timer.start();
    }

    public void pause() {
        timer.pause();
    }

    public void toggleNotesMode() {
        notesMode = !notesMode;
    }

    private void finish(Status end) {
        status = end;
        timer.pause();
    }

    // ----- state for the UI -----

    public Board board() { return board; }
    public int mistakes() { return mistakes; }
    public Status status() { return status; }
    public boolean notesMode() { return notesMode; }
    public int notesMask(int r, int c) { return notes[r][c]; }
    public long elapsedSeconds() { return timer.elapsedSeconds(); }

    /** Points for a finished game. Only a win scores; a loss or a solver finish gives 0. */
    public int score() {
        if (status != Status.WON) return 0;
        long raw = SCORE_BASE - SCORE_PER_SECOND * elapsedSeconds() - (long) SCORE_PER_MISTAKE * mistakes;
        return (int) Math.max(0, raw);
    }
}