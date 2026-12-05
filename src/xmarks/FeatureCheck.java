package xmarks;
import xmarks.model.Board;
import xmarks.model.GameSession;
import xmarks.storage.SaveManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

// tests the multi-cell selection, notes, erase, undo and reset features
public class FeatureCheck {
    private static int failures = 0; // counts failed tests

    // prints if a test passed or failed
    private static void check(String what, boolean ok){
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
        if (!ok){
            failures++;
        }
    }

    // checks if a specific number is saved as a note in a cell
    private static boolean hasNote(GameSession s, int r, int c, int d){
        return (s.notesMask(r, c) & (1 << (d - 1))) != 0;
    }

    public static void main(String[] args){
        // checks if entering an answer removes matching notes from related cells
        GameSession s = new GameSession(new Board());
        s.toggleNotesMode();

        for (int[] cell : new int[][] {{0, 5}, {5, 0}, {1, 1}, {7, 7}, {4, 2}}){
            s.enter(cell[0], cell[1], 1);
        }

        s.enter(0, 5, 2); 
        s.toggleNotesMode();
        s.enter(0, 0, 1); 

        check("note 1 gone from same row", !hasNote(s, 0, 5, 1));
        check("note 1 gone from same column", !hasNote(s, 5, 0, 1));
        check("note 1 gone from same box", !hasNote(s, 1, 1, 1));
        check("note 1 gone from same diagonal", !hasNote(s, 7, 7, 1));
        check("note 1 kept in an unrelated cell", hasNote(s, 4, 2, 1));
        check("other notes in a cleaned cell are kept", hasNote(s, 0, 5, 2));

        // checks if undo restores the removed notes
        s.undo();
        check("undo puts the cleared notes back", hasNote(s, 0, 5, 1) && hasNote(s, 5, 0, 1)
                && hasNote(s, 1, 1, 1) && hasNote(s, 7, 7, 1));

        // checks if notes can be added to several selected cells
        GameSession m = new GameSession(new Board());
        m.toggleNotesMode();

        List<int[]> row = List.of(new int[] {3, 0}, new int[] {3, 1}, new int[] {3, 2});
        m.enterNotes(row, 5);

        check("note added to all selected cells", hasNote(m, 3, 0, 5) && hasNote(m, 3, 1, 5) && hasNote(m, 3, 2, 5));

        // entering the same note again should remove it
        m.enterNotes(row, 5);
        check("same key again removes it from all", !hasNote(m, 3, 0, 5) && !hasNote(m, 3, 1, 5));

        m.toggleNotesMode();
        m.enter(6, 0, 4);
        m.enter(6, 1, 5);
        m.enter(6, 2, 6);

        // erases all selected cells at once
        m.erase(List.of(new int[] {6, 0}, new int[] {6, 1}, new int[] {6, 2}));
        check("erase clears every selected cell",
                m.board().get(6, 0) == 0 && m.board().get(6, 1) == 0 && m.board().get(6, 2) == 0);

        // one undo restores all erased numbers
        m.undo();
        check("one undo restores the whole multi-erase",
                m.board().get(6, 0) == 4 && m.board().get(6, 1) == 5 && m.board().get(6, 2) == 6);

        m.undo();
        check("the next undo goes back to the entry before it", m.board().get(6, 2) == 0 && m.board().get(6, 1) == 5);

        Board puzzle = new Board();
        puzzle.place(0, 0, 9);
        puzzle.lockFilledCells();

        GameSession r = new GameSession(puzzle);
        r.enter(1, 1, 3);
        r.enter(1, 2, 3); 

        r.toggleNotesMode();
        r.enter(5, 5, 7);
        r.toggleNotesMode();
        r.reset();

        check("reset keeps the given digit", r.board().get(0, 0) == 9 && r.board().isGiven(0, 0));
        check("reset removes the player's digits", r.board().get(1, 1) == 0);
        check("reset clears notes", r.notesMask(5, 5) == 0);
        check("reset clears mistakes", r.mistakes() == 0);
        check("reset clears undo history", !r.undo());
        check("game is still playable after reset", r.enter(1, 1, 3).accepted());

        try{
            Path dir = Files.createTempDirectory("xmarks-notes");
            SaveManager saves = new SaveManager(dir.resolve("save.txt"));

            GameSession n = new GameSession(new Board());
            n.enter(0, 0, 5);

            // adds notes to two cells
            n.toggleNotesMode();
            n.enter(4, 4, 1);
            n.enter(4, 4, 3);
            n.enter(8, 1, 9);

            saves.save(n);
            GameSession back = saves.load().orElseThrow();

            check("saved notes come back after loading", back.notesMask(4, 4) == 5 && back.notesMask(8, 1) == 256);
            check("saved digits still come back", back.board().get(0, 0) == 5);

            Files.writeString(dir.resolve("old.txt"), Files.readString(dir.resolve("save.txt")).replaceAll("(?m)^note .*\\n", ""));
            GameSession old = new SaveManager(dir.resolve("old.txt")).load().orElseThrow();

            check("a save file without notes still loads", old.board().get(0, 0) == 5 && old.notesMask(4, 4) == 0);

            Files.writeString(dir.resolve("bad.txt"), Files.readString(dir.resolve("save.txt")) + "note 99 99 7\nnote 1 1 oops\n");

            check("a damaged note line is refused safely", new SaveManager(dir.resolve("bad.txt")).load().isEmpty());

        } catch (java.io.IOException e){
            check("notes test could run: " + e.getMessage(), false);
        }

        System.out.println(failures == 0 ? "\nAll checks passed." : "\n" + failures + " check(s) FAILED.");
        System.exit(failures == 0 ? 0 : 1);
    }
}