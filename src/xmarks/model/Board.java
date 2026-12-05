package xmarks.model;

// stores the sudoku grid and marks the original given numbers

public final class Board{
    public static final int SIZE = 9;
    public static final int BOX = 3;

    private final int[][] cells = new int[SIZE][SIZE];
    private final boolean[][] given = new boolean[SIZE][SIZE];

    // gets the number in a cell
    public int get(int r, int c){
        return cells[r][c];
    }

    // checks if a number was part of the original puzzle
    public boolean isGiven(int r, int c){
        return given[r][c];
    }

    // checks if a cell is on the main diagonal
    public static boolean onMainDiagonal(int r, int c){
        return r == c;
    }

    // checks if a cell is on the other diagonal
    public static boolean onAntiDiagonal(int r, int c){
        return r + c == SIZE - 1;
    }

    // checks if placing a number breaks any sudoku rule
    public Rule findConflict(int r, int c, int d){
        for (int i = 0; i < SIZE; i++){
            if (i != c && cells[r][i] == d) return Rule.ROW;
        }

        for (int i = 0; i < SIZE; i++){
            if (i != r && cells[i][c] == d) return Rule.COLUMN;
        }

        int br = r / BOX * BOX, bc = c / BOX * BOX;

        for (int i = br; i < br + BOX; i++){
            for (int j = bc; j < bc + BOX; j++){
                if ((i != r || j != c) && cells[i][j] == d) return Rule.BOX;
            }
        }

        if (onMainDiagonal(r, c)){
            for (int i = 0; i < SIZE; i++){
                if (i != r && cells[i][i] == d) return Rule.DIAGONAL;
            }
        }

        if (onAntiDiagonal(r, c)){
            for (int i = 0; i < SIZE; i++){
                if (i != r && cells[i][SIZE - 1 - i] == d) return Rule.DIAGONAL;
            }
        }

        return null;
    }

    // places a number if it does not break any rules
    public MoveResult place(int r, int c, int d){
        if (given[r][c]) return MoveResult.locked();

        Rule broken = findConflict(r, c, d);
        if (broken != null) return MoveResult.broke(broken, d);

        cells[r][c] = d;
        return MoveResult.ok();
    }

    // removes a number if the cell is not locked
    public boolean clear(int r, int c){
        if (given[r][c] || cells[r][c] == 0) return false;

        cells[r][c] = 0;
        return true;
    }

    // removes all numbers entered by the player
    public void clearEntries(){
        for (int r = 0; r < SIZE; r++){
            for (int c = 0; c < SIZE; c++){
                if (!given[r][c]) cells[r][c] = 0;
            }
        }
    }

    // checks if two different cells share a row, column, box or diagonal
    public static boolean arePeers(int r1, int c1, int r2, int c2){
        if (r1 == r2 && c1 == c2) return false;

        return r1 == r2 || c1 == c2
                || (r1 / BOX == r2 / BOX && c1 / BOX == c2 / BOX)
                || (onMainDiagonal(r1, c1) && onMainDiagonal(r2, c2))
                || (onAntiDiagonal(r1, c1) && onAntiDiagonal(r2, c2));
    }

    // checks if all cells have numbers
    public boolean isComplete(){
        for (int[] row : cells){
            for (int v : row){
                if (v == 0) return false;
            }
        }
        return true;
    }

    // creates a copy of the board, including the given numbers
    public Board copy(){
        Board b = new Board();

        for (int r = 0; r < SIZE; r++){
            b.cells[r] = cells[r].clone();
            b.given[r] = given[r].clone();
        }

        return b;
    }

    // loads a solved grid into the board
    public void load(int[][] grid){
        for (int r = 0; r < SIZE; r++){
            cells[r] = grid[r].clone();
        }
    }

    // locks a filled cell so it cannot be changed
    public void lock(int r, int c){
        if (cells[r][c] != 0) given[r][c] = true;
    }

    // locks all cells that already have numbers
    public void lockFilledCells(){
        for (int r = 0; r < SIZE; r++){
            for (int c = 0; c < SIZE; c++){
                given[r][c] = cells[r][c] != 0;
            }
        }
    }

    // reads a puzzle from text and checks if its format is valid
    public static Board parse(String text){
        String s = text.replaceAll("\\s+", "").replace('.', '0');

        if (s.length() != SIZE * SIZE) return null;

        Board b = new Board();

        for (int i = 0; i < s.length(); i++){
            char ch = s.charAt(i);

            if (ch < '0' || ch > '9') return null;

            b.cells[i / SIZE][i % SIZE] = ch - '0';
        }

        return b;
    }

    // converts the board into text that can be saved
    public String toText(){
        StringBuilder sb = new StringBuilder();

        for (int r = 0; r < SIZE; r++){
            for (int c = 0; c < SIZE; c++){
                sb.append(cells[r][c]);
            }

            sb.append('\n');
        }

        return sb.toString();
    }
}