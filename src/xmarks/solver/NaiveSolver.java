package xmarks.solver;

import xmarks.model.Board;

import java.util.Optional;

/**
 * The "original" to compare BitmaskSolver against: textbook backtracking for Sudoku X.
 *
 * It visits the empty cells in reading order (left to right, top to bottom) and, for each one,
 * tries the digits 1 to 9. A digit is accepted when isSafe finds it nowhere in the cell's row,
 * column, 3x3 box or diagonal, which is a scan of the grid every time. Undoing a placement just
 * means setting the cell back to 0 as the recursion returns. There are no bitmasks, no undo
 * stack and no choice of which cell to fill next.
 *
 * Costs, with m empty cells and N = 9:
 *   time   O(N^m * N) in the worst case: up to N digits per cell, one O(N) scan per digit
 *   space  O(N^2) for the grid plus O(m) for the recursion
 */
public final class NaiveSolver {
    private final int[] grid = new int[81];
    private long placements;
    private long limit = Long.MAX_VALUE;
    private boolean limitHit;

    /** Stops the search after this many placements. Reading order can take very long on hard puzzles. */
    public void setPlacementLimit(long limit) {
        this.limit = limit;
    }

    /** True when the last run stopped because it reached the placement limit. */
    public boolean limitReached() {
        return limitHit;
    }

    /** Number of digits tried and placed in the last run. Same meaning as BitmaskSolver's counter. */
    public long placementsTried() {
        return placements;
    }

    /** Solves from the board as it stands. The board is not modified. Empty when unsolvable or cut off by the limit. */
    public Optional<int[][]> solve(Board board) {
        placements = 0;
        limitHit = false;
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) grid[r * 9 + c] = board.get(r, c);
        }
        // Starting digits must not clash with each other.
        for (int i = 0; i < 81; i++) {
            if (grid[i] != 0 && !isSafe(i, grid[i])) return Optional.empty();
        }
        if (!search(0)) return Optional.empty();
        int[][] out = new int[9][9];
        for (int i = 0; i < 81; i++) out[i / 9][i % 9] = grid[i];
        return Optional.of(out);
    }

    private boolean search(int cell) {
        while (cell < 81 && grid[cell] != 0) cell++; // skip filled cells, reading order
        if (cell == 81) return true;
        for (int d = 1; d <= 9; d++) {
            if (!isSafe(cell, d)) continue;
            if (placements >= limit) {
                limitHit = true;
                return false;
            }
            grid[cell] = d;
            placements++;
            if (search(cell + 1)) return true;
            grid[cell] = 0;
            if (limitHit) return false;
        }
        return false;
    }

    /** Scans the row, column, box and diagonals for digit d, ignoring the cell itself. */
    private boolean isSafe(int cell, int d) {
        int r = cell / 9, c = cell % 9;
        for (int i = 0; i < 9; i++) {
            if (i != c && grid[r * 9 + i] == d) return false;
            if (i != r && grid[i * 9 + c] == d) return false;
        }
        int br = r / 3 * 3, bc = c / 3 * 3;
        for (int i = br; i < br + 3; i++) {
            for (int j = bc; j < bc + 3; j++) {
                if ((i != r || j != c) && grid[i * 9 + j] == d) return false;
            }
        }
        if (r == c) {
            for (int i = 0; i < 9; i++) if (i != r && grid[i * 9 + i] == d) return false;
        }
        if (r + c == 8) {
            for (int i = 0; i < 9; i++) if (i != r && grid[i * 9 + (8 - i)] == d) return false;
        }
        return true;
    }
}
