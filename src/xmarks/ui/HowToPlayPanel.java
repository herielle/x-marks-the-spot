package xmarks.ui;

// shows the game rules and controls
public class HowToPlayPanel extends InfoPanel{
    private static final String BODY =
            "Fill every cell with a digit from 1 to 9 so that no digit repeats in any row, column, "
            + "3×3 box, or either of the two long diagonals.\n\n"
            + "Select a cell, then click a number on the pad or press a digit on your keyboard. "
            + "An entry that breaks a rule is refused, and the message names the rule involved. "
            + "Each refusal adds a mistake, and the game ends at 3 mistakes.\n\n"
            + "Erase clears the selected cell, Undo takes back your last entry, and the pencil "
            + "switches to notes. A correct digit also clears its note from the cells that share "
            + "its row, column, box or diagonal.\n\n"
            + "To pick several cells, Ctrl/Cmd+click, Shift+click, drag, or press Shift+arrows. "
            + "Ctrl/Cmd+A selects them all. With several cells selected, digits become notes and "
            + "Erase clears them all.\n\n"
            + "RESET starts the puzzle over. SOLVE finishes it from the board as you left it. "
            + "Arrows move, N toggles notes, Esc pauses.";

    public HowToPlayPanel(Runnable onBack){
        super("How to play", BODY, onBack);
    }
}