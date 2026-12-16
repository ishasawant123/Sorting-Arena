import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;

/** Colours for Sorting Arena. Keep SortingArena.java unchanged and RUN THIS FILE. */
public class SortingArenaColor {

    static Color hex(int rgb) { return new Color(rgb); }

    static final int[] CARDS = {0xD5E4FD, 0xDAD6FC, 0xE4D6FC, 0xEBD6FC, 0xF7D6FC, 0xD6E9FF, 0xE6D9FC};

    static SortingArena app;

    static Object get(String name) throws Exception {
        java.lang.reflect.Field f = SortingArena.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(app);
    }

    /** Same drawing as before, then white cards and the plain background are tinted. */
    static class ColorStage extends SortingArena.StagePanel {
        @Override protected void paintComponent(Graphics g) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            int full = Math.max(h, aux ? 305 : 190);   // height needed to show every row
            BufferedImage img = new BufferedImage(w, full, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            g2.setColor(hex(0xF4F6F9));
            g2.fillRect(0, 0, w, full);
            int lo = cur == null ? -1 : cur.lo;
            if (cur != null) cur.lo = -1;              // no faded cards
            super.paintComponent(g2);
            if (cur != null) cur.lo = lo;
            g2.dispose();
            int n = Math.max(1, vals.length);
            int slot = Math.max(30, Math.min(84, (w - 24) / n));
            int ch = Math.max(44, Math.min(64, Math.max(26, slot - 8)));
            int x0 = (w - slot * n) / 2, yAux = 72 + ch + 70;
            for (int y = 0; y < full; y++) {
                boolean row = (y >= 72 && y < 72 + ch) || (aux && y >= yAux && y < yAux + ch);
                for (int x = 0; x < w; x++) {
                    int p = img.getRGB(x, y) & 0xFFFFFF;
                    if (p == 0xF4F6F9) {
                        img.setRGB(x, y, 0);              // see-through, gradient shows behind
                    } else if (p == 0xFFFFFF && row && x >= x0 && x < x0 + slot * n) {
                        img.setRGB(x, y, 0xFF000000 | CARDS[((x - x0) / slot) % CARDS.length]);
                    }
                }
            }
            int sw = (int) Math.round(w * (h / (double) full));   // shrink to fit if too short
            Graphics2D out = (Graphics2D) g.create();
            out.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            out.setPaint(new GradientPaint(0, 0, hex(0xEAF2FF), w, 0, hex(0xFDF0E6)));
            out.fillRect(0, 0, w, h);
            out.drawImage(img, (w - sw) / 2, 0, sw, h, null);
            out.dispose();
        }
    }

    static void stripe(Container c, int rgb) {
        JComponent j = (JComponent) c;
        j.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(4, 0, 0, 0, hex(rgb)),
            BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(hex(0xD3DAE3)),
                BorderFactory.createEmptyBorder(8, 14, 14, 14))));
        Component t = ((BorderLayout) j.getLayout()).getLayoutComponent(BorderLayout.NORTH);
        if (t instanceof JLabel) t.setForeground(hex(rgb).darker());
    }

    static void fill(Object o, int bg, int fg) {
        JComponent c = (JComponent) o;
        c.setBackground(hex(bg));
        c.setForeground(hex(fg));
    }

    static void button(Object o, int bg, int fg) {
        AbstractButton b = (AbstractButton) o;
        fill(b, bg, fg);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
    }

    static void apply() throws Exception {
        // animated stage
        SortingArena.StagePanel old = (SortingArena.StagePanel) get("stage");
        ColorStage stage = new ColorStage();
        stage.setData(old.vals, old.aux);
        stage.show(null, old.cur, null, false, 0, false);
        Container card = old.getParent();
        card.remove(old);
        card.add(stage, BorderLayout.CENTER);
        java.lang.reflect.Field f = SortingArena.class.getDeclaredField("stage");
        f.setAccessible(true);
        f.set(app, stage);

        // blue gradient header
        JComponent top = (JComponent) ((Component) get("algoBox")).getParent();
        top.setBorder(new javax.swing.border.AbstractBorder() {
            @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setPaint(new GradientPaint(0, 0, hex(0x2B7FFF), w, h, hex(0x1F4A8F)));
                g2.fillRect(x, y, w, h);
                g2.dispose();
            }
            @Override public Insets getBorderInsets(Component c) { return new Insets(12, 14, 14, 14); }
        });
        Object error = get("errLabel");
        for (Component c : top.getComponents()) {
            if (c instanceof JLabel) c.setForeground(c == error ? hex(0xFFD5D5) : Color.WHITE);
            if (c instanceof JPanel) {
                button(((JPanel) c).getComponent(0), 0x0F1F3D, 0xFFFFFF);
                button(((JPanel) c).getComponent(1), 0xFFFFFF, 0x101B26);
            }
        }

        // coloured top lines
        stripe(card, 0x2B7FFF);
        stripe(((Component) get("msgCards")).getParent(), 0x14B8A6);
        stripe(((Component) get("scrub")).getParent().getParent(), 0xEC4899);
        stripe(((Component) get("aboutName")).getParent(), 0x2B7FFF);
        stripe(((Component) get("codePanel")).getParent(), 0xEA7A12);
        stripe(((Component) get("logArea")).getParent().getParent().getParent(), 0x8B5CF6);
        fill(get("aboutName"), 0xFFFFFF, 0x1D5FB8);

        // chips, message area, buttons, complexity boxes
        fill(get("lblStep"), 0xE5F0FF, 0x123F7A);
        fill(get("lblCmp"), 0xFFF3D6, 0x6B4A00);
        fill(get("lblMove"), 0xFFE4E5, 0x8A1F23);
        fill(get("lblInfo"), 0xF0E9FF, 0x4C2A9E);
        fill(get("lblScore"), 0xE1F6EB, 0x14633E);
        for (String s : new String[]{"msgArea", "quizText", "quizOpts", "msgCards"}) fill(get(s), 0xF0FBFA, 0x101B26);
        ((Component) get("quizText")).getParent().setBackground(hex(0xF0FBFA));
        button(get("btnRestart"), 0x64748B, 0xFFFFFF);
        button(get("btnBack"), 0x0EA5E9, 0xFFFFFF);
        button(get("btnPlay"), 0x22A06B, 0xFFFFFF);
        button(get("btnNext"), 0x2B7FFF, 0xFFFFFF);
        button(get("btnEnd"), 0xF07514, 0xFFFFFF);
        int[] box = {0xDDF4E8, 0xFFE4E5, 0xFFE4E5, 0xDDF4E8, 0xDDF4E8};
        JLabel[] cx = (JLabel[]) get("cxVals");
        for (int i = 0; i < 5; i++) {
            cx[i].setFont(new Font(Font.MONOSPACED, Font.BOLD, 9));   // fits O(n log n)
            cx[i].getParent().setBackground(hex(box[i]));
        }

        // pseudocode keywords (checked repeatedly because the lines change with the algorithm)
        javax.swing.Timer t = new javax.swing.Timer(50, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                try {
                    for (JLabel l : (JLabel[]) get("codeLines")) {
                        String s = l.getText();
                        if (s.startsWith("<html>")) continue;
                        s = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace(" ", "&nbsp;");
                        s = s.replaceAll("\\b(repeat|for|to|if|not|stop|while|and|return)\\b", "<b color='#1D5FB8'>$1</b>");
                        s = s.replaceAll("\\b(swap|quickSort|mergeSort)\\b", "<b color='#7C3AED'>$1</b>");
                        l.setText("<html><nobr>" + s + "</nobr></html>");
                        l.setFont(l.getFont().deriveFont(11f));      // fits the long lines
                    }
                } catch (Exception ex) { ex.printStackTrace(); }
            }
        });
        t.start();
        app.revalidate();
        app.repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                try {
                    UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
                    app = new SortingArena();
                    apply();
                    app.setVisible(true);
                } catch (Exception ex) { ex.printStackTrace(); }
            }
        });
    }
}
