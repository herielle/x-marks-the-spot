package xmarks;

import xmarks.model.Board;
import xmarks.solver.BitmaskSolver;
import xmarks.solver.NaiveSolver;
import xmarks.solver.PuzzleGenerator;

import java.util.Arrays;
import java.util.Optional;
import java.util.Random;

/**
 * Runs NaiveSolver (reading order, isSafe scan) and BitmaskSolver (bitmasks, undo stack, fewest
 * candidates first) on the same puzzles and prints placements and time for each.
 *
 * Run:  java -cp out xmarks.Benchmark          (optional arguments: puzzles-per-level seed)
 *
 * Placements are the fair measure of search effort. Time also counts the work done per
 * placement, which is larger for BitmaskSolver (it scans all 81 cells to choose the next one).
 * The naive solver is cut off at NAIVE_LIMIT placements so a hard puzzle cannot hang the run.
 */
public class Benchmark {
    private static final int[] CLUES = {40, 34, 28, 24, 22};
    private static final long NAIVE_LIMIT = 20_000_000L;

    public static void main(String[] args) {
        int perLevel = args.length > 0 ? Integer.parseInt(args[0]) : 10;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 2026;
        Random rnd = new Random(seed);

        BitmaskSolver fast = new BitmaskSolver();
        NaiveSolver naive = new NaiveSolver();
        naive.setPlacementLimit(NAIVE_LIMIT);

        // Warm up the JIT so the first rows are not unfairly slow.
        for (int i = 0; i < 3; i++) {
            Board warm = PuzzleGenerator.generate(34, rnd);
            fast.solve(warm);
            naive.solve(warm);
        }
        rnd = new Random(seed);

        System.out.printf("Puzzles per level: %d, seed: %d, naive cut-off: %,d placements%n%n", perLevel, seed, NAIVE_LIMIT);
        System.out.printf("%-6s | %-26s | %-26s | %-9s | %s%n", "clues", "NaiveSolver (avg)", "BitmaskSolver (avg)", "placement", "agree");
        System.out.printf("%-6s | %-12s %-13s | %-12s %-13s | %-9s |%n", "", "placements", "time", "placements", "time", "ratio");
        System.out.println("-".repeat(86));

        for (int clues : CLUES) {
            long nPlace = 0, fPlace = 0, nNanos = 0, fNanos = 0;
            int cutOffs = 0, agreed = 0, compared = 0;
            for (int i = 0; i < perLevel; i++) {
                Board puzzle = PuzzleGenerator.generate(clues, rnd);

                long t0 = System.nanoTime();
                Optional<int[][]> a = naive.solve(puzzle);
                nNanos += System.nanoTime() - t0;
                nPlace += naive.placementsTried();
                boolean cut = naive.limitReached();
                if (cut) cutOffs++;

                long t1 = System.nanoTime();
                Optional<int[][]> b = fast.solve(puzzle);
                fNanos += System.nanoTime() - t1;
                fPlace += fast.placementsTried();

                if (!cut) { // puzzles have one solution, so finished runs must give the same grid
                    compared++;
                    if (a.isPresent() && b.isPresent() && Arrays.deepEquals(a.get(), b.get())) agreed++;
                }
            }
            System.out.printf("%-6d | %,12d %10.2f ms | %,12d %10.3f ms | %8.1fx | %d/%d%s%n",
                    clues, nPlace / perLevel, nNanos / 1e6 / perLevel,
                    fPlace / perLevel, fNanos / 1e6 / perLevel,
                    fPlace == 0 ? 0.0 : (double) nPlace / fPlace, agreed, compared,
                    cutOffs > 0 ? "   (" + cutOffs + " naive run(s) hit the cut-off, so its numbers are lower bounds)" : "");
        }

        // The extreme case: an empty board, where there is nothing to guide the search.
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
