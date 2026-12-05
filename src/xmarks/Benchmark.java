package xmarks;

import xmarks.model.Board;
import xmarks.solver.BitmaskSolver;
import xmarks.solver.NaiveSolver;
import xmarks.solver.PuzzleGenerator;
import java.util.Arrays;
import java.util.Optional;
import java.util.Random;

// compares the NaiveSolver and BitmaskSolver using the same puzzles
// shows how many placements each solver tries and how long it takes
public class Benchmark {
    private static final int[] CLUES = {40, 34, 28, 24, 22}; 
    private static final long NAIVE_LIMIT = 20_000_000L; 

    public static void main(String[] args){
        // gets the number of puzzles and random seed from the arguments
        int perLevel = args.length > 0 ? Integer.parseInt(args[0]) : 10;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 2026;
        Random rnd = new Random(seed);

        BitmaskSolver fast = new BitmaskSolver();
        NaiveSolver naive = new NaiveSolver();
        naive.setPlacementLimit(NAIVE_LIMIT);

        // runs a few puzzles first to warm up the program
        for (int i = 0; i < 3; i++){
            Board warm = PuzzleGenerator.generate(34, rnd);
            fast.solve(warm);
            naive.solve(warm);
        }
        rnd = new Random(seed);

        System.out.printf("Puzzles per level: %d, seed: %d, naive cut-off: %,d placements%n%n", perLevel, seed, NAIVE_LIMIT);
        System.out.printf("%-6s | %-26s | %-26s | %-9s | %s%n", "clues", "NaiveSolver (avg)", "BitmaskSolver (avg)", "placement", "agree");
        System.out.printf("%-6s | %-12s %-13s | %-12s %-13s | %-9s |%n", "", "placements", "time", "placements", "time", "ratio");
        System.out.println("-".repeat(86));

        for (int clues : CLUES){
            long nPlace = 0, fPlace = 0, nNanos = 0, fNanos = 0;
            int cutOffs = 0, agreed = 0, compared = 0;

            for (int i = 0; i < perLevel; i++){
                Board puzzle = PuzzleGenerator.generate(clues, rnd);

                // runs the naive solver and records its time and placements
                long t0 = System.nanoTime();
                Optional<int[][]> a = naive.solve(puzzle);
                nNanos += System.nanoTime() - t0;
                nPlace += naive.placementsTried();

                // checks if the naive solver reached its placement limit
                boolean cut = naive.limitReached();
                if (cut){ cutOffs++; }

                // runs the bitmask solver and records its time and placements
                long t1 = System.nanoTime();
                Optional<int[][]> b = fast.solve(puzzle);
                fNanos += System.nanoTime() - t1;
                fPlace += fast.placementsTried();

                // checks if both solvers found the same solution
                if (!cut){
                    compared++;
                    if (a.isPresent() && b.isPresent() && Arrays.deepEquals(a.get(), b.get())){ agreed++; }
                }
            }

            System.out.printf("%-6d | %,12d %10.2f ms | %,12d %10.3f ms | %8.1fx | %d/%d%s%n",
                    clues, nPlace / perLevel, nNanos / 1e6 / perLevel,
                    fPlace / perLevel, fNanos / 1e6 / perLevel,
                    fPlace == 0 ? 0.0 : (double) nPlace / fPlace, agreed, compared,
                    cutOffs > 0 ? "   (" + cutOffs + " naive run(s) hit the cut-off, so its numbers are lower bounds)" : "");
        }

        // tests both solvers using an empty board
        // this is a harder case because there are no given numbers to guide the search
        Board empty = new Board();

        long t0 = System.nanoTime();
        naive.solve(empty);
        long nn = System.nanoTime() - t0, np = naive.placementsTried();

        t0 = System.nanoTime();
        fast.solve(empty);
        long fn = System.nanoTime() - t0, fp = fast.placementsTried();
        System.out.printf("%n%-6s | %,12d %10.2f ms | %,12d %10.3f ms |%n", "empty", np, nn / 1e6, fp, fn / 1e6);
    }
}