package com.staysphere.gui;

import javax.swing.Icon;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;

/**
 * PROXY PATTERN (Week 14) + the Icon interface (Week 9).
 * The proxy stands in for the real icon. It only creates the real icon
 * the first time the icon has to be painted (this is called "lazy loading").
 */
public class IconProxy implements Icon {

    private final Color color;
    private final int size;
    private Icon realIcon;          // null until it is really needed

    public IconProxy(Color color, int size) {
        this.color = color;
        this.size = size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        if (realIcon == null) {
            realIcon = new CircleIcon(color, size);   // created only now
        }
        realIcon.paintIcon(c, g, x, y);
    }

    @Override
    public int getIconWidth() { return size; }   // the proxy can answer this without the real icon

    @Override
    public int getIconHeight() { return size; }

    /** The REAL icon: draws a coloured circle. */
    private static class CircleIcon implements Icon {
        private final Color color;
        private final int size;

        CircleIcon(Color color, int size) {
            this.color = color;
            this.size = size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            g.setColor(color);
            g.fillOval(x, y, size, size);
        }

        @Override
        public int getIconWidth() { return size; }

        @Override
        public int getIconHeight() { return size; }
    }
}
