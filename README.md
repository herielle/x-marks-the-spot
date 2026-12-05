# X Marks The Spot: Diagonal Sudoku

CMSC 122 Project, University of the Philippines Tacloban, First Semester AY 2026–2027.
Author: Herielle G. Margallo

A Sudoku X game (rows, columns, 3×3 boxes and both diagonals) written in Java with Swing.
The player fills the board, gets a warning for any move that breaks a rule, and can press
SOLVE to have the program finish the puzzle from the board's current state.

## Requirements
Java JDK 17 or newer (`javac -version` to check).

## Folder layout
- `src/`        source code (package `xmarks`)
- `resources/`  images and fonts used by the game (keep this folder next to `dist/`)
- `dist/`       packaged jar
- `testcases/`  puzzle inputs used in the demo videos
- `README.md`   this file

## Run the packaged game
From the project folder:

    java -jar dist/<name-of-the-jar>.jar

## Build from source and run
From the project folder (Mac/Linux):

    javac -d out $(find src -name "*.java")
    java -cp out xmarks.Main

On Windows:

    dir /s /b src\*.java > sources.txt
    javac -d out @sources.txt
    java -cp out xmarks.Main

To rebuild the jar:

    jar cfe dist/<name-of-the-jar>.jar xmarks.Main -C out .

## Tests and benchmark

    java -cp out xmarks.FeatureCheck       # notes, erase, undo, reset, save/load checks
    java -cp out xmarks.Benchmark 10 2026  # NaiveSolver vs BitmaskSolver

## Solvers
- `BitmaskSolver` (used by the game): backtracking with bitmasks and fewest-candidates cell choice.
- `NaiveSolver` (baseline for comparison): plain backtracking in reading order.

See the Time and Complexity Report for the analysis and measured results.

## Credits and references
Norvig, P. (2006). Solving every Sudoku puzzle. https://www.norvig.com/sudoku.html
(source of the fewest-candidates idea; no code copied).
<List any images, fonts or other assets made by others here, with their source and license.>
