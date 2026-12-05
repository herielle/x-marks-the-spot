package xmarks;
import xmarks.ui.AppWindow;
import javax.swing.SwingUtilities;

// launches the game window. 
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AppWindow().open());
    }
}