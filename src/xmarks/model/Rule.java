package xmarks.model;

// the four rules of diagonal sudoku
public enum Rule {
    ROW("in this row"),
    COLUMN("in this column"),
    BOX("in this 3×3 box"),
    DIAGONAL("on this diagonal");

    private final String phrase;

    Rule(String phrase){
        this.phrase = phrase;
    }

    public String phrase(){
        return phrase;
    }
}