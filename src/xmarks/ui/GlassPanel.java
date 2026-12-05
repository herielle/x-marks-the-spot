package xmarks.ui;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

// creates a rounded and transparent glass panel
public class GlassPanel extends JPanel{
    private final int arc;
    private final int darken;

    public GlassPanel(int arc){ this(arc, 0); }

    public GlassPanel(int arc, int darken){
        this.arc = arc;
        this.darken = darken;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g){
        Graphics2D g2 = Theme.smooth(g);

        if(darken > 0){
            g2.setColor(new Color(8, 22, 31, darken));
            g2.fill(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, arc, arc));
        }

        paintGlass(g2, 0, 0, getWidth(), getHeight(), arc, 0);
        g2.dispose();
    }

    // draws the glass effect with a gradient and border
    static void paintGlass(Graphics2D g2, float x, float y, float w, float h, int arc, int boost){
        RoundRectangle2D shape = new RoundRectangle2D.Float(x + 1, y + 1, w - 2, h - 2, arc, arc);

        g2.setPaint(new GradientPaint(x, y, new Color(255, 255, 255, clamp(84 + boost)),
                x, y + h, new Color(255, 255, 255, clamp(40 + boost))));
        g2.fill(shape);

        g2.setStroke(new BasicStroke(1.6f));
        g2.setPaint(new Color(255, 255, 255, clamp(150 + boost)));
        g2.draw(shape);
    }

    // keeps the transparency value between 0 and 255
    private static int clamp(int alpha){ return Math.max(0, Math.min(255, alpha)); }
}