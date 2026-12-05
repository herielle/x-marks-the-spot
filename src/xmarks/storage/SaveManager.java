package xmarks.storage;

import xmarks.model.Board;
import xmarks.model.GameSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// saves and loads the current game using a text file
// the file is stored in the user's home folder so the game can still save on Windows
public final class SaveManager {
    private final Path file;

    public SaveManager(){
        this(Path.of(System.getProperty("user.home"), ".xmarks", "save.txt"));
    }

    public SaveManager(Path file){
        this.file = file;
    }

    // checks if a save file exists
    public boolean exists(){
        return Files.isRegularFile(file);
    }

    // saves the game while it is still in progress
    // deletes the save file if the game is already finished
    public boolean save(GameSession session){
        if (session.status() != GameSession.Status.PLAYING){
            return clear();
        }
        
        Board board = session.board();
        StringBuilder sb = new StringBuilder("# X Marks The Spot save file\n");
        sb.append(board.toText());
        
        for (int r = 0; r < Board.SIZE; r++){
            for (int c = 0; c < Board.SIZE; c++) sb.append(board.isGiven(r, c) ? '1' : '0');
            sb.append('\n');
        }
        
        sb.append("mistakes=").append(session.mistakes()).append('\n');
        sb.append("seconds=").append(session.elapsedSeconds()).append('\n');
        
        for (int r = 0; r < Board.SIZE; r++){
            for (int c = 0; c < Board.SIZE; c++){
                int mask = session.notesMask(r, c);
                if (mask != 0 && board.get(r, c) == 0) sb.append("note ").append(r).append(' ').append(c).append(' ').append(mask).append('\n');
            }
        }

        try {
            Files.createDirectories(file.toAbsolutePath().getParent());

            // writes to a temporary file first to protect the old save
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, sb.toString(), StandardCharsets.UTF_8);
            
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e){
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            
            return true;
        } catch (IOException e){
            return false;
        }
    }

    // loads the saved game or returns empty if the file is missing or damaged
    public Optional<GameSession> load(){
        if (!exists()) return Optional.empty();
        try {
            List<String> grids = new ArrayList<>();
            
            int mistakes = 0;
            long seconds = 0;
            int[][] notes = new int[Board.SIZE][Board.SIZE];

            for (String raw : Files.readAllLines(file, StandardCharsets.UTF_8)){
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                
                if (line.matches("[0-9]{9}")) grids.add(line);
                
                else if (line.startsWith("mistakes=")) mistakes = Integer.parseInt(line.substring(9).trim());
                
                else if (line.startsWith("seconds=")) seconds = Long.parseLong(line.substring(8).trim());
                
                else if (line.startsWith("note ")){
                    String[] part = line.split("\\s+");
                    int r = Integer.parseInt(part[1]), c = Integer.parseInt(part[2]);
                    if (r >= 0 && r < Board.SIZE && c >= 0 && c < Board.SIZE) notes[r][c] = Integer.parseInt(part[3]);
                }
            }
            
            if (grids.size() != 9 && grids.size() != 18) return Optional.empty();

            Board board = Board.parse(String.join("", grids.subList(0, 9)));
            
            if (board == null) return Optional.empty();

            if (grids.size() == 18){
                for (int r = 0; r < Board.SIZE; r++){
                    for (int c = 0; c < Board.SIZE; c++){
                        if (grids.get(9 + r).charAt(c) == '1') board.lock(r, c);
                    }
                }
            }

            // checks if the saved board follows the Sudoku rules
            for (int r = 0; r < Board.SIZE; r++){
                for (int c = 0; c < Board.SIZE; c++){
                    int d = board.get(r, c);
                    if (d != 0 && board.findConflict(r, c, d) != null) return Optional.empty();
                }
            }
            
            GameSession session = GameSession.restore(board, mistakes, seconds);
            session.restoreNotes(notes);
            return Optional.of(session);

        } catch (IOException | NumberFormatException | ArrayIndexOutOfBoundsException e){
            return Optional.empty();
        }
    }

    // deletes the saved game file
    public boolean clear(){
        try {
            Files.deleteIfExists(file);
            return true;
        } catch (IOException e){
            return false;
        }
    }
}
