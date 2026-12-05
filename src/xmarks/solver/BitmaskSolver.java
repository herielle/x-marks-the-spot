
package xmarks.solver;

import xmarks.model.Board;

import java.util.Optional;
import java.util.Random;

// solves Sudoku X using backtracking
// uses bitmasks to track used numbers and selects the cell with the fewest possible numbers
public final class BitmaskSolver {
    private static final int ALL = 0x1FF;
    private static final int FULL = -1;
    private static final int DEAD = -2;

    private final int[] grid = new int[81];
    private final int[] rowMask = new int[9];
    private final int[] colMask = new int[9];
    
    private final int[] boxMask = new int[9];
    private int mainMask;
    private int antiMask;
    
    private final UndoStack undo = new UndoStack();
    private Random rnd;

    // stores the possible numbers of the selected cell
    private int pickedCandidates;

    // counts how many number placements were tried
    private long placements;

    // solves the board and returns the completed grid if a solution exists
    public Optional<int[][]> solve(Board board){
        return run(board, null);
    }

    // solves the board using random number order
    public Optional<int[][]> solveRandomly(Board board, Random random){
        return run(board, random);
    }

    // counts how many solutions the board has up to the given limit
    public int countSolutions(Board board, int limit){
        rnd = null;
        if (!load(board)) return 0;
        return count(limit);
    }
    public long placementsTried(){
        return placements;
    }

    // prepares the board and starts solving
    private Optional<int[][]> run(Board board, Random random){
        rnd = random;

        if (!load(board) || !search()) return Optional.empty();

        int[][] out = new int[9][9];

        for (int i = 0; i < 81; i++){
            out[i / 9][i % 9] = grid[i];
        }

        return Optional.of(out);
    }

    // resets the solver and copies the numbers from the board
    private boolean load(Board board){
        java.util.Arrays.fill(grid, 0);
        java.util.Arrays.fill(rowMask, 0);
        java.util.Arrays.fill(colMask, 0);
        java.util.Arrays.fill(boxMask, 0);

        mainMask = 0;
        antiMask = 0;
        placements = 0;

        while (undo.size() > 0){
            undo.pop();
        }

        for (int r = 0; r < 9; r++){
            for (int c = 0; c < 9; c++){
                int d = board.get(r, c);

                if (d == 0) continue;
                if ((usedMask(r, c) & bit(d)) != 0) return false;

                place(r * 9 + c, d);
            }
        }

        return true;
    }

    // selects the empty cell with the fewest possible numbers
    private int pickCell(){
        int best = FULL;
        int bestCount = 10;

        for (int cell = 0; cell < 81; cell++){
            if (grid[cell] != 0) continue;

            int candidates = ~usedMask(cell / 9, cell % 9) & ALL;
            int n = Integer.bitCount(candidates);

            if (n == 0) return DEAD;

            if (n < bestCount){
                best = cell;
                bestCount = n;
                pickedCandidates = candidates;

                if (n == 1) break;
            }
        }

        return best;
    }

    // tries possible numbers until the puzzle is solved
    private boolean search(){
        int cell = pickCell();

        if (cell == FULL) return true;
        if (cell == DEAD) return false;

        int mark = undo.size();

        for (int digit : digitsOf(pickedCandidates)){
            place(cell, digit);
            undo.push(cell, digit);
            placements++;

            if (search()) return true;

            rollbackTo(mark);
        }

        return false;
    }

    // counts the possible solutions using backtracking
    private int count(int limit){
        int cell = pickCell();

        if (cell == FULL) return 1;
        if (cell == DEAD) return 0;

        int total = 0;
        int mark = undo.size();

        for (int digit : digitsOf(pickedCandidates)){
            place(cell, digit);
            undo.push(cell, digit);

            total += count(limit - total);
            rollbackTo(mark);

            if (total >= limit) break;
        }

        return total;
    }

    // gets the possible numbers and shuffles them if random order is enabled
    private int[] digitsOf(int candidates){
        int[] digits = new int[Integer.bitCount(candidates)];
        int i = 0;

        for (int remaining = candidates; remaining != 0; remaining &= remaining - 1){
            digits[i++] = Integer.numberOfTrailingZeros(remaining) + 1;
        }

        if (rnd != null){
            for (int j = digits.length - 1; j > 0; j--){
                int k = rnd.nextInt(j + 1);
                int tmp = digits[j];
                digits[j] = digits[k];
                digits[k] = tmp;
            }
        }

        return digits;
    }

    // removes placements until the undo stack reaches the saved position
    private void rollbackTo(int mark){
        while (undo.size() > mark){
            int packed = undo.pop();
            unplace(UndoStack.cellOf(packed), UndoStack.digitOf(packed));
        }
    }

    // gets all numbers already used in the cell's row, column, box and diagonals
    private int usedMask(int r, int c){
        int used = rowMask[r] | colMask[c] | boxMask[r / 3 * 3 + c / 3];

        if (Board.onMainDiagonal(r, c)) used |= mainMask;
        if (Board.onAntiDiagonal(r, c)) used |= antiMask;

        return used;
    }

    // places a number and updates the used numbers in its row, column, box and diagonals
    private void place(int cell, int d){
        int r = cell / 9, c = cell % 9, b = bit(d);

        grid[cell] = d;
        rowMask[r] |= b;
        colMask[c] |= b;
        boxMask[r / 3 * 3 + c / 3] |= b;

        if (Board.onMainDiagonal(r, c)) mainMask |= b;
        if (Board.onAntiDiagonal(r, c)) antiMask |= b;
    }

    // removes a number and updates the used numbers
    private void unplace(int cell, int d){
        int r = cell / 9, c = cell % 9, b = bit(d);

        grid[cell] = 0;
        rowMask[r] &= ~b;
        colMask[c] &= ~b;
        boxMask[r / 3 * 3 + c / 3] &= ~b;

        if (Board.onMainDiagonal(r, c)) mainMask &= ~b;
        if (Board.onAntiDiagonal(r, c)) antiMask &= ~b;
    }

    // converts a number into its bitmask value
    private static int bit(int digit){
        return 1 << (digit - 1);
    }
}