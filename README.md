# Test cases for X Marks The Spot

Each `.txt` file here is a game in the same plain-text format the game saves itself
(open any of them in a text editor). Loading one means copying it over the game's save file.

## How to load a test case

1. **Close the game completely.** It writes its save file when it closes, which would overwrite your copy.
2. Copy the test case over the save file:
   - Mac / Linux: `mkdir -p ~/.xmarks && cp testcases/01_easy.txt ~/.xmarks/save.txt`
   - Windows (Command Prompt): `mkdir "%USERPROFILE%\.xmarks"` then `copy testcases\01_easy.txt "%USERPROFILE%\.xmarks\save.txt"`
3. Start the game and press **PLAY**. It resumes the board from the file.

A finished game deletes the save file, so copy the file again before each run.
Coordinates below are 1-based: row 1 is the top row, column 1 is the left column.

## The test cases

| File | What it is | What to do | Expected result |
|---|---|---|---|
| `01_easy.txt` | Easy puzzle, 40 clues, one solution | Place a legal digit. Then type a digit already in that row, column, box or diagonal. | The legal digit is placed. The repeat is refused with a message naming the rule, the cells flash red, and Mistakes goes to 1/3. |
| `02_hard.txt` | Hard puzzle, 22 clues, one solution | Press **SOLVE**. | Solved at once; the popup reads "SOLVED BY THE PROGRAM". |
| `03_empty.txt` | Empty board | Press **SOLVE**. | A complete valid Sudoku X grid is built from nothing. |
| `04_no_solution.txt` | Legal board with no solution: the blue entry at row 1, col 3 (digit 8) is wrong | Press **SOLVE**. Then **Erase** that cell and press **SOLVE** again. | First: "No solution from this board". After erasing: it solves. |
| `05_nearly_solved.txt` | Three empty cells: row 1 col 1 = 8, row 5 col 5 = 9, row 9 col 9 = 3 | Enter the three digits. | WIN screen with a score and the time. |
| `06_two_mistakes.txt` | Already 2 mistakes | Enter a digit that breaks a rule. | The third mistake ends the game: GAME OVER. |
| `07_notes_demo.txt` | Pencil notes already on the board | Select row 1 col 1 and enter 3 (normal mode, not pencil). | The note 3 disappears from row 1 col 5, row 6 col 1 and row 2 col 3. The 3 at row 2 col 6 stays (it shares no row, column, box or diagonal), and the note 4 in the cleared cells stays. **Undo** brings the notes back. |

## Other things worth showing in the demo videos

- **Saving after every action:** place a digit, close the window, start the game, press PLAY. The board comes back.
- **Select many cells:** Ctrl/Cmd+click, Shift+click, drag, Shift+arrows, Ctrl/Cmd+A. Press **N** for pencil mode and a digit goes on all selected cells; **Erase** clears them all.
- **Reset:** place a few digits, press **RESET**, confirm. Only the starting digits remain, and mistakes and time start over.
- **The algorithm comparison:** run `java -cp out xmarks.Benchmark` and show the placement counts for both solvers.
