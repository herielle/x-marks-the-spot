package xmarks.model;

// stores the result of a player's move
// tells if the move was accepted or rejected and why
public record MoveResult(boolean accepted, Rule rule, String message) {
    public static MoveResult ok(){
        return new MoveResult(true, null, "");
    }

    public static MoveResult broke(Rule rule, int digit){
        return new MoveResult(false, rule, digit + " already appears " + rule.phrase() + ".");
    }

    public static MoveResult over(){
        return new MoveResult(false, null, "The game has ended.");
    }

    public static MoveResult locked(){
        return new MoveResult(false, null, "That cell belongs to the puzzle and cannot be changed.");
    }
}