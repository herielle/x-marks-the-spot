package xmarks.ui;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// contains the colors, fonts and image loading used by the game
// also provides backup fonts and image handling if files are missing
public final class Theme {
    private Theme() {}

    // main game colors
    public static final Color NAVY = new Color(0x08161F);
    public static final Color TEAL = new Color(0x1F6670);
    public static final Color CYAN = new Color(0x3FD9D0);
    public static final Color LOGO = new Color(0xF7D793);
    public static final Color LOGO_SHADOW = new Color(0x6F9068);
    public static final Color TEXT = new Color(0xF4ECC8);
    public static final Color STAR = new Color(0xE8C9A0);
    public static final Color HILL_TOP = new Color(0xC9D9A8);
    public static final Color HILL_BOTTOM = new Color(0x4A735F);

    // colors used on the game screen
    public static final Color FRAME = new Color(0xF8EAE4); // board border
    public static final Color CELL = new Color(0xF6E6E0); // empty cell
    public static final Color CELL_DIAGONAL = new Color(0xEFD5CC);
    public static final Color CELL_PEER = new Color(0xC9DAE6); // related cells
    public static final Color CELL_SAME = new Color(0xD3E5C3); // cells with the same number
    public static final Color CELL_SELECTED = new Color(0xA7C5DB);
    public static final Color CELL_ERROR = new Color(0xE57F7F);
    public static final Color GRID_THICK = new Color(0x41647A);
    public static final Color GRID_THIN = new Color(0x8AA3AE);
    public static final Color DIGIT_GIVEN = new Color(0x2C4658);
    public static final Color DIGIT_ENTRY = new Color(0x3D5FB5);
    public static final Color NOTE = new Color(0x5C7A89);
    public static final Color PAD = new Color(0xB5B993);
    public static final Color PAD_BORDER = new Color(0x4C6573);
    public static final Color CARD = new Color(0xF9E4DC);
    public static final Color SCORE_BOX = new Color(0xB6C0AA);
    public static final Color INK = new Color(0x2B4A5A);

    private static final Map<String, Font> fonts = new HashMap<>();
    private static final Map<String, BufferedImage> images = new HashMap<>();

    private static Set<String> families;
    private static List<Path> resourceDirs;

    public static Font title(float size){
        Font custom = loadFont("/fonts/title.ttf");
        if (custom != null){
            return custom.deriveFont(size);
        }

        // uses another installed font if the custom font is missing
        String family = pick(Font.SANS_SERIF, "Arial Rounded MT Bold", "Segoe UI Black", "Trebuchet MS", "Verdana");
        return new Font(family, Font.BOLD, 12).deriveFont(size);
    }

    public static Font body(float size, int style){
        Font custom = loadFont("/fonts/body.ttf");
        if (custom != null){
            return custom.deriveFont(style, size);
        }

        String family = pick(Font.SANS_SERIF, "Montserrat", "Segoe UI", "Helvetica Neue", "Arial");
        return new Font(family, style, 12).deriveFont(size);
    }

    public static Color mix(Color a, Color b, double t){
        t = Math.max(0, Math.min(1, t));
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    // loads an image from the resources folder
    public static BufferedImage image(String name){
        String path = "/" + name;

        // checks if the image was already loaded
        if (images.containsKey(path)){
            return images.get(path);
        }

        BufferedImage img = null;
        try (InputStream in = open(path)){
            if (in != null){
                img = ImageIO.read(in);
            }
        } catch (Exception ignored){
            // treats a damaged image as a missing image
        }

        images.put(path, img);
        return img;
    }

    // resizes an image in smaller steps to keep it from looking jagged
    public static BufferedImage scale(BufferedImage src, int w, int h){
        BufferedImage cur = src;
        int cw = src.getWidth(), ch = src.getHeight();

        // repeatedly reduces the image size by half
        while (cw / 2 >= w && ch / 2 >= h){
            cw /= 2;
            ch /= 2;
            cur = resample(cur, cw, ch);
        }

        // performs the final resize
        return (cw == w && ch == h) ? cur : resample(cur, w, h);
    }

    private static BufferedImage resample(BufferedImage src, int w, int h){
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();

        // makes the resized image smoother
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();

        return out;
    }

    static Graphics2D smooth(Graphics g){
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g2;
    }

    // looks for a file first in the classpath, then in the resources folders
    private static InputStream open(String path){
        InputStream in = Theme.class.getResourceAsStream(path);
        if (in != null){
            return in;
        }

        // checks the possible resources folders
        for (Path dir : resourceDirs()){
            Path file = dir.resolve(path.substring(1));

            if (Files.isRegularFile(file)){
                try{
                    return Files.newInputStream(file);
                } catch (IOException ignored){
                    // tries the next folder if the file cannot be opened
                }
            }
        }
        return null;
    }

    // finds the possible locations of the resources folder
    private static List<Path> resourceDirs(){
        if (resourceDirs != null){
            return resourceDirs;
        }

        List<Path> bases = new ArrayList<>();

        // gets the location of the compiled program
        try{
            Path code = Path.of(Theme.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            bases.add(Files.isDirectory(code) ? code : code.getParent());
        } catch (Exception ignored){
            // continues using the current folder
        }

        bases.add(Path.of("").toAbsolutePath());

        List<Path> dirs = new ArrayList<>();

        // checks the current folder and the folder above it
        for (Path base : bases){
            for (Path p = base; p != null && dirs.size() < 12; p = p.getParent()){
                Path candidate = p.resolve("resources");

                if (Files.isDirectory(candidate) && !dirs.contains(candidate)){
                    dirs.add(candidate);
                }

                if (p.equals(base.getParent())){
                    break;
                }
            }
        }

        resourceDirs = dirs;
        return dirs;
    }

    private static Font loadFont(String path){
        if (fonts.containsKey(path)){ return fonts.get(path); }

        Font font = null;
        try (InputStream in = open(path)){
            if (in != null){
                font = Font.createFont(Font.TRUETYPE_FONT, in);
            }
        } catch (Exception ignored){}

        fonts.put(path, font);
        return font;
    }

    private static String pick(String fallback, String... wanted){
        if (families == null){
            families = new HashSet<>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        }

        for (String name : wanted){
            if (families.contains(name)){
                return name;
            }
        }
        return fallback;
    }
}