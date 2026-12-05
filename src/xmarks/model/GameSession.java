package xmarks.model;

import xmarks.util.GameTimer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

// handles one game, including the board, timer, mistakes, undo and notes
public final class GameSession {
    public static final int MAX_MISTAKES = 3;

    // score settings
    private static final int SCORE_BASE = 100_000;
    private static final int SCORE_PER_SECOND = 100;
    private static final int SCORE_PER_MISTAKE = 5_000;

    public enum Status { PLAYING, WON, LOST, SOLVED_BY_PROGRAM }

    // stores a move so it can be undone later
    private record Move(int r, int c, int previous, int next, int ownNotes,
                        List<int[]> removedNotes, boolean joinsPrevious) {}

    private final Board board;
    private final GameTimer timer = new GameTimer();
    private final Deque<Move> history = new ArrayDeque<>();
    
    private final int[][] notes = new int[Board.SIZE][Board.SIZE];
    private int mistakes;
    private boolean notesMode;
    
    private Status status = Status.PLAYING;
    private Consumer<GameSession> onChange = s -> {};

    // creates a new game session
    public GameSession(Board board){
        this.board = board;
    }

    // restores a saved game
    public static GameSession restore(Board board, int mistakes, long seconds){
        GameSession s = new GameSession(board);
        s.mistakes = Math.max(0, Math.min(mistakes, MAX_MISTAKES - 1));
        s.timer.setElapsedSeconds(seconds);
        return s;
    }

    // restores the saved pencil notes
    public void restoreNotes(int[][] masks){
        for (int r = 0; r < Board.SIZE; r++){
            for (int c = 0; c < Board.SIZE; c++){
                int m = masks[r][c];
                if (m > 0 && m <= 0x1FF && board.get(r, c) == 0) notes[r][c] = m;
            }
        }
    }

    // sets what happens when the game changes
    public void setOnChange(Consumer<GameSession> listener){
        this.onChange = listener == null ? s -> {} : listener;
    }

    // enters a number into the board
    public MoveResult enter(int r, int c, int d){
        if (status != Status.PLAYING) return MoveResult.over();

        if (notesMode){
            if (board.get(r, c) == 0 && !board.isGiven(r, c)){
                notes[r][c] ^= 1 << (d - 1);
                onChange.accept(this);
            }
            return MoveResult.ok();
        }

        int previous = board.get(r, c);
        MoveResult result = board.place(r, c, d);

        if (result.accepted()){
            if (previous != d){
                int own = notes[r][c];
                notes[r][c] = 0;
                List<int[]> removed = clearPeerNotes(r, c, d);
                history.push(new Move(r, c, previous, d, own, removed, false));
            }
            if (board.isComplete()) finish(Status.WON);
        } else if (result.rule() != null){
            mistakes++;
            if (mistakes >= MAX_MISTAKES) finish(Status.LOST);
        }

        onChange.accept(this);
        return result;
    }

    // erases a number or its pencil notes
    public boolean erase(int r, int c){
        return erase(List.of(new int[] {r, c}));
    }

    // erases several selected cells
    public boolean erase(List<int[]> cells){
        if (status != Status.PLAYING) return false;

        boolean changed = false, firstMove = true;

        for (int[] cell : cells){
            int r = cell[0], c = cell[1];
            int previous = board.get(r, c);

            if (board.clear(r, c)){
                history.push(new Move(r, c, previous, 0, 0, List.of(), !firstMove));
                firstMove = false;
                changed = true;
            } else if (previous == 0 && notes[r][c] != 0){
                notes[r][c] = 0;
                changed = true;
            }
        }

        if (changed) onChange.accept(this);
        return changed;
    }

    // adds or removes pencil notes from selected cells
    public boolean enterNotes(List<int[]> cells, int d){
        if (status != Status.PLAYING || !notesMode) return false;

        int bit = 1 << (d - 1);
        List<int[]> targets = new ArrayList<>();
        boolean allHave = true;

        for (int[] cell : cells){
            if (board.get(cell[0], cell[1]) != 0 || board.isGiven(cell[0], cell[1])) continue;

            targets.add(cell);
            if ((notes[cell[0]][cell[1]] & bit) == 0) allHave = false;
        }

        if (targets.isEmpty()) return false;

        for (int[] cell : targets){
            if (allHave) notes[cell[0]][cell[1]] &= ~bit;
            else notes[cell[0]][cell[1]] |= bit;
        }

        onChange.accept(this);
        return true;
    }

    // removes a pencil note from cells that share a rule with the entered number
    private List<int[]> clearPeerNotes(int r, int c, int d){
        int bit = 1 << (d - 1);
        List<int[]> removed = new ArrayList<>();

        for (int i = 0; i < Board.SIZE; i++){
            for (int j = 0; j < Board.SIZE; j++){
                if (Board.arePeers(r, c, i, j) && (notes[i][j] & bit) != 0){
                    notes[i][j] &= ~bit;
                    removed.add(new int[] {i, j});
                }
            }
        }

        return removed;
    }

    // undoes the last move
    public boolean undo(){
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

    // restores the pencil notes removed by a move
    private void restoreNotes(Move m){
        if (m.previous() == 0) notes[m.r()][m.c()] = m.ownNotes();

        int bit = 1 << (m.next() - 1);

        for (int[] cell : m.removedNotes()){
            if (board.get(cell[0], cell[1]) == 0) notes[cell[0]][cell[1]] |= bit;
        }
    }

    // resets the game and removes all player entries
    public void reset(){
        if (status != Status.PLAYING) return;

        board.clearEntries();

        for (int[] row : notes){
            java.util.Arrays.fill(row, 0);
        }

        history.clear();
        mistakes = 0;

        boolean wasRunning = timer.isRunning();
        timer.reset();

        if (wasRunning) timer.start();

        onChange.accept(this);
    }

    // displays the solution provided by the solver
    public void applySolution(int[][] grid){
        if (status != Status.PLAYING) return;

        board.load(grid);
        history.clear();
        finish(Status.SOLVED_BY_PROGRAM);
        onChange.accept(this);
    }

    // starts the timer
    public void start(){
        if (status == Status.PLAYING) timer.start();
    }

    // pauses the timer
    public void pause(){
        timer.pause();
    }

    // switches pencil mode on or off
    public void toggleNotesMode(){
        notesMode = !notesMode;
    }

    // ends the game and stops the timer
    private void finish(Status end){
        status = end;
        timer.pause();
    }

    // returns the game information
    public Board board(){ return board; }
    public int mistakes(){ return mistakes; }
    public Status status(){ return status; }
    public boolean notesMode(){ return notesMode; }
    public int notesMask(int r, int c){ return notes[r][c]; }
    public long elapsedSeconds(){ return timer.elapsedSeconds(); }

    // calculates the final score
    public int score(){
        if (status != Status.WON) return 0;

        long raw = SCORE_BASE - SCORE_PER_SECOND * elapsedSeconds() - (long) SCORE_PER_MISTAKE * mistakes;
        return (int) Math.max(0, raw);
    }
}
