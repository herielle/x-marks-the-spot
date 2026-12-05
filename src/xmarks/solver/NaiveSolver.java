package xmarks.solver;
import xmarks.model.Board;
import java.util.Optional;

// basic backtracking solver used to compare with BitmaskSolver
// checks empty cells from left to right, top to bottom
// tries numbers from 1 to 9 and checks if each number follows the sudoku rules
public final class NaiveSolver {
    private final int[] grid = new int[81];
    private long placements;
    private long limit = Long.MAX_VALUE;
    private boolean limitHit;

    public void setPlacementLimit(long limit){ this.limit = limit; }
    public boolean limitReached(){ return limitHit; }

    public long placementsTried(){ return placements; }

    // solves the board without changing the original board
    public Optional<int[][]> solve(Board board){
        placements = 0;
        limitHit = false;

        for (int r = 0; r < 9; r++){
            for (int c = 0; c < 9; c++){
                grid[r * 9 + c] = board.get(r, c);
            }
        }

        // checks if the starting numbers follow the sudoku rules
        for (int i = 0; i < 81; i++){
            if (grid[i] != 0 && !isSafe(i, grid[i])) return Optional.empty();
        }

        if (!search(0)) return Optional.empty();

        int[][] out = new int[9][9];

        for (int i = 0; i < 81; i++){
            out[i / 9][i % 9] = grid[i];
        }

        return Optional.of(out);
    }

    // tries numbers until the board is solved
    private boolean search(int cell){
        // skips cells that already have numbers
        while (cell < 81 && grid[cell] != 0) cell++;

        if (cell == 81) return true;

        for (int d = 1; d <= 9; d++){
            if (!isSafe(cell, d)) continue;

            if (placements >= limit){
                limitHit = true;
                return false;
            }

            grid[cell] = d;
            placements++;

            if (search(cell + 1)) return true;

            // removes the number if it does not lead to a solution
            grid[cell] = 0;

            if (limitHit) return false;
        }

        return false;
    }

    // checks if a number already exists in the row, column, box or diagonals
    private boolean isSafe(int cell, int d){
        int r = cell / 9, c = cell % 9;

        for (int i = 0; i < 9; i++){
            if (i != c && grid[r * 9 + i] == d) return false;
            if (i != r && grid[i * 9 + c] == d) return false;
        }

        int br = r / 3 * 3, bc = c / 3 * 3;

        for (int i = br; i < br + 3; i++){
            for (int j = bc; j < bc + 3; j++){
                if ((i != r || j != c) && grid[i * 9 + j] == d) return false;
            }
        }

        if (r == c){
            for (int i = 0; i < 9; i++){
                if (i != r && grid[i * 9 + i] == d) return false;
            }
        }
        if (r + c == 8){
            for (int i = 0; i < 9; i++){
                if (i != r && grid[i * 9 + (8 - i)] == d) return false;
            }
        }
        return true;
    }
}