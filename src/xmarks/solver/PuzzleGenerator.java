package xmarks.solver;
import xmarks.model.Board;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

// generates a Sudoku X puzzle with only one possible solution
// first creates a complete board, then removes numbers while checking if the puzzle still has one solution
public final class PuzzleGenerator {
    private PuzzleGenerator(){}

    // generates a puzzle with the requested number of clues
    public static Board generate(int clues, Random rnd){
        if (clues <= 0) return new Board();

        // creates a complete board using random number order
        BitmaskSolver solver = new BitmaskSolver();
        int[][] full = solver.solveRandomly(new Board(), rnd)
                .orElseThrow(() -> new IllegalStateException("an empty board always has a solution"));

        Board puzzle = new Board();
        puzzle.load(full);

        List<Integer> order = new ArrayList<>();

        for (int i = 0; i < 81; i++){
            order.add(i);
        }

        Collections.shuffle(order, rnd);

        int remaining = 81;

        // removes numbers while keeping only one possible solution
        for (int cell : order){
            if (remaining <= clues) break;

            int r = cell / 9, c = cell % 9;
            int digit = puzzle.get(r, c);

            puzzle.clear(r, c);

            if (solver.countSolutions(puzzle, 2) == 1){
                remaining--;
            } else {
                // puts the number back if removing it creates another solution
                puzzle.place(r, c, digit);
            }
        }

        // locks the remaining numbers
        puzzle.lockFilledCells();
        return puzzle;
    }
}