# X Marks The Spot: Diagonal Sudoku

CMSC 122 Project, University of the Philippines Tacloban, First Semester AY 2026–2027.
Author: Herielle G. Margallo

A Sudoku X game (rows, columns, 3×3 boxes and both diagonals) written in Java with Swing.
The player fills the board, gets a warning for any move that breaks a rule, and can press
SOLVE to have the program finish the puzzle from the board's current state.

## Requirements
- Mac app: none. It includes its own Java runtime.
- JAR or building from source: Java JDK 17 or newer (`javac -version` to check).

## Folder layout
- `src/`         source code (package `xmarks`)
- `resources/`   images and fonts used by the game
- `dist/`        runnable jar (`XMarksTheSpot.jar`, images included)
- `XMarksTheSpot-mac.zip`   macOS app (unzip to get `X Marks The Spot.app`)
- `testcases/`   puzzle inputs used in the demo videos
- `README.md`    this file

## Run the Mac app
Unzip `XMarksTheSpot-mac.zip` and open `X Marks The Spot.app`.
The app is not signed. If macOS refuses to open it, right-click the app, choose Open,
then click Open again. This is only needed the first time.

## Run the jar (Mac, Windows, Linux)
From the project folder:

    java -jar dist/XMarksTheSpot.jar

## Build from source and run
From the project folder (Mac/Linux):

    javac --release 17 -d out $(find src -name "*.java")
    java -cp out xmarks.Main

On Windows:

    dir /s /b src\*.java > sources.txt
    javac --release 17 -d out @sources.txt
    java -cp out xmarks.Main

To rebuild the jar (the `-C resources .` part packs the images into it):

    mkdir -p dist
    jar cfe dist/XMarksTheSpot.jar xmarks.Main -C out . -C resources .

To rebuild the Mac app (run on a Mac):

    jpackage --type app-image --name "X Marks The Spot" \
      --input dist --main-jar XMarksTheSpot.jar --main-class xmarks.Main \
      --dest app

## Tests and benchmark

    java -cp out xmarks.FeatureCheck       # notes, erase, undo, reset, save/load checks
    java -cp out xmarks.Benchmark 10 2026  # NaiveSolver vs BitmaskSolver

## Saved game
The latest board is saved after every action to `~/.xmarks/save.txt`
and restored when the game is opened again.

## Solvers
- `BitmaskSolver` (used by the game): backtracking with bitmasks, an undo stack,
  and fewest-candidates cell choice.
- `NaiveSolver` (baseline for comparison): plain backtracking in reading order.

See the Time and Complexity Report for the analysis and measured results.

## Credits and references
All images, fonts, and code were created by the developer, except for the idea below.

Norvig, P. (2006). Solving every Sudoku puzzle. https://www.norvig.com/sudoku.html
(source of the fewest-candidates idea; no code copied).