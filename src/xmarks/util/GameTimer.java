package xmarks.util;

// keeps track of how much time the player has spent playing
// does not depend on Swing, so it can also be used in tests
public final class GameTimer {
    private long accumulatedNanos = 0; 
    private long startedAt = 0; 
    private boolean running = false;

    // starts the timer
    public void start(){
        if (running){ return; }

        startedAt = System.nanoTime();
        running = true;
    }

    // pauses the timer and saves the time passed
    public void pause(){
        if (!running){ return; }

        accumulatedNanos += System.nanoTime() - startedAt;
        running = false;
    }

    public void reset(){
        accumulatedNanos = 0;
        running = false;
    }

    public void setElapsedSeconds(long seconds){
        accumulatedNanos = Math.max(0, seconds) * 1_000_000_000L;
        running = false;
    }

    public boolean isRunning(){ return running; }

    public long elapsedSeconds(){
        long nanos = accumulatedNanos + (running ? System.nanoTime() - startedAt : 0);
        return nanos / 1_000_000_000L;
    }

    public static String clock(long seconds){ return String.format("%02d:%02d", seconds / 60, seconds % 60); }
    public static String words(long seconds){ return String.format("%02dm %02ds", seconds / 60, seconds % 60); }
}