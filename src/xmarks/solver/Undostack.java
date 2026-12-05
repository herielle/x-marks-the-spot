package xmarks.solver;
import java.util.Arrays;

// stores the numbers placed during solving so they can be undone later
// each entry stores the cell number and the digit in one integer
final class UndoStack {
    private int[] data = new int[96];
    private int size = 0;

    void push(int cell, int digit){
        if (size == data.length) data = Arrays.copyOf(data, size * 2);
        data[size++] = (cell << 4) | digit;
    }

    int pop(){ return data[--size]; }
    int size(){ return size; }

    // gets the cell number from the stored entry
    static int cellOf(int packed){ return packed >> 4; }

    // gets the digit from the stored entry
    static int digitOf(int packed){ return packed & 15; }
}
