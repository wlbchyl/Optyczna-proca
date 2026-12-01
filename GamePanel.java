import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;

public class GamePanel extends JPanel {

    public static final double PXJ = 5.0;
    private static final double ARM = 20;

    private enum Pociagnij {NULL, DZIALO, KAT, OGNISKOWA, CEL}

    private final OptProca m;
    private boolean podglad_toru = false;
    private Pociagnij pociagnij = Pociagnij.NULL;
    private double ciagX, ciagY;

    public GamePanel(OptProca model) {
        this.m = model;
        setPreferredSize(new Dimension((int) (2 * OptProca.X_MAX * PXJ), (int) (2 * OptProca.Y_MAX * PXJ)));
        setBackground(Motiv.HAUPTHINTERGRUND);
        m.addListener(() -> repaint());

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                pociagnij = pick(e.getPoint());
                double x = wx(e.getX()), y = wy(e.getY());
                if (pociagnij == Pociagnij.DZIALO) { ciagX = x + m.dDzialo; ciagY = y - m.hdzialo; }
                else if (pociagnij == Pociagnij.CEL) { ciagX = x - m.do_celu.x; ciagY = y - m.do_celu.y; }
                zatwierdzStrzala(e);
            }
            @Override public void mouseDragged(MouseEvent e) { zatwierdzStrzala(e); }
            @Override public void mouseReleased(MouseEvent e) { pociagnij = Pociagnij.NULL; }
            @Override public void mouseMoved(MouseEvent e) {
                setCursor(pick(e.getPoint()) == Pociagnij.NULL
                        ? Cursor.getDefaultCursor() : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(e -> m.ustawDzialo(m.hdzialo, m.dDzialo, m.alfDzialo - e.getWheelRotation()));
    }

    public void czyPodgladToru(boolean flag) { if (podglad_toru != flag) { podglad_toru = flag; repaint(); } }

    private int sx(double x) { return (int) Math.round(getWidth() / 2.0 + x * PXJ); }
    private int sy(double y) { return (int) Math.round(getHeight() / 2.0 - y * PXJ); }
    private double wx(int px) { return (px - getWidth() / 2.0) / PXJ; }
    private double wy(int py) { return (getHeight() / 2.0 - py) / PXJ; }

    // ---- obsługa myszy ----

    private Point punktObrotu() {
        double th = Math.toRadians(m.alfDzialo);
        return new Point(sx(-m.dDzialo + ARM * Math.cos(th)), sy(m.hdzialo + ARM * Math.sin(th)));
    }

    private boolean czyWDziale(Point p) {
        double theta = Math.toRadians(m.alfDzialo);
        double dx = p.x - sx(-m.dDzialo), dy = p.y - sy(m.hdzialo);
        double lx = dx * Math.cos(theta) - dy * Math.sin(theta);
        double ly = dx * Math.sin(theta) + dy * Math.cos(theta);
        return lx >= -50 && lx <= 2 && Math.abs(ly) <= 10;
    }

    private Pociagnij pick(Point p) {
        if (m.stan == OptProca.Stan.PROPAGACJA) return Pociagnij.NULL;
        if (!m.trzyma()) {
            if (p.distance(punktObrotu()) <= 10) return Pociagnij.KAT;
            if (p.distance(sx(-m.dDzialo), sy(m.hdzialo)) <= 16 || czyWDziale(p)) return Pociagnij.DZIALO;
        }
        if (m.tryb == OptProca.Tryb.TRENING) {
            if (p.distance(sx(-m.foc), sy(0)) <= 10 || p.distance(sx(m.foc), sy(0)) <= 10) return Pociagnij.OGNISKOWA;
            if (p.distance(sx(m.do_celu.x), sy(m.do_celu.y)) <= Math.max(12, OptProca.TOR_POCISKU * PXJ + 4)) {
                return Pociagnij.CEL;
            }
        }
        return Pociagnij.NULL;
    }

    private void zatwierdzStrzala(MouseEvent e) {
        double x = wx(e.getX()), y = wy(e.getY());
        switch (pociagnij) {
            case DZIALO:
                m.ustawDzialo((int) Math.round(y - ciagY), (int) Math.round(-(x - ciagX)), m.alfDzialo);
                break;
            case KAT: {
                double dx = x + m.dDzialo, dy = y - m.hdzialo;
                int nachyl = (int) Math.round(Math.toDegrees(Math.atan2(dy, Math.max(dx, 0.01))));
                m.ustawDzialo(m.hdzialo, m.dDzialo, nachyl);
                break;
            }
            case OGNISKOWA:
                m.setFoc((int) Math.round(Math.abs(x)));
                break;
            case CEL:
                m.setTarget((int) Math.round(x - ciagX), (int) Math.round(y - ciagY));
                break;
            default:
                break;
        }
    }


    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        rysujKartezjusza(g, getWidth(), getHeight());
        rysujOgniskowa(g);
        rysujMiejscaPrzeszle(g);
        rysujSoczewke(g);
        rysujCel(g);
        if (podglad_toru) rysujNico(g);
        rysujDzialo(g);
        rysujBeam(g);
    }

    private void rysujKartezjusza(Graphics2D g, int w, int h) {
        g.setFont(Motiv.schrift(Font.PLAIN, 12));
        // siatka co 10 jednostek, symetrycznie względem początku układu - oś optyczna leży na linii siatki
        int xMax = ((int) (w / 2.0 / PXJ) / 10 + 1) * 10;
        int yMax = ((int) (h / 2.0 / PXJ) / 10 + 1) * 10;

        for (int x = -xMax; x <= xMax; x += 10) {
            g.setColor(x == 0 ? Color.LIGHT_GRAY : new Color(222, 230, 240));
            g.drawLine(sx(x), 0, sx(x), h);
        }
        for (int y = -yMax; y <= yMax; y += 10) {
            g.setColor(y == 0 ? Color.LIGHT_GRAY : new Color(235, 235, 235));
            g.drawLine(0, sy(y), w, sy(y));
        }
        g.setStroke(new BasicStroke(1.8f));
        g.setColor(Motiv.DUNKLER_HIMMEL);
        g.drawLine(0, sy(0), w, sy(0));          // oś optyczna (x)
        g.setColor(Motiv.DUNKELVIOLETT);
        g.drawLine(sx(0), 0, sx(0), h);          // płaszczyzna soczewki (y)
        g.setStroke(new BasicStroke(1f));
        g.setColor(Motiv.DUNKLER_HIMMEL);
        g.drawString("x", w - 12, sy(0) - 6);
        g.setColor(Motiv.DUNKELVIOLETT);
        g.drawString("y", sx(0) + 6, 12);
        g.setColor(Color.DARK_GRAY);
        for (int x = -xMax; x <= xMax; x += 10) {
            if (x != 0) g.drawString(String.valueOf(x), sx(x) - 8, sy(0) + 14);
        }
        for (int y = -yMax; y <= yMax; y += 10) {
            if (y != 0) g.drawString(String.valueOf(y), sx(0) + 4, sy(y) + 4);
        }
    }

    /** Ogniska F i F'. W trybie treningowym są chwytane myszą, więc rysowane większe, z obwódką. */
    private void rysujOgniskowa(Graphics2D g) {
        boolean czyTrening = m.tryb == OptProca.Tryb.TRENING;
        int r = czyTrening ? 5 : 3;
        g.setFont(Motiv.schrift(Font.BOLD, 13));
        for (int s = -1; s <= 1; s += 2) {
            g.setColor(s < 0 ? Motiv.DUNKLER_HIMMEL : Motiv.BLAU);
            int cx = sx(s * m.foc), cy = sy(0);
            g.fillOval(cx - r, cy - r, 2 * r, 2 * r);
            if (czyTrening) {
                g.setStroke(new BasicStroke(1.5f));
                g.drawOval(cx - r - 3, cy - r - 3, 2 * r + 6, 2 * r + 6);
                g.setStroke(new BasicStroke(1f));
            }
            g.drawString(s < 0 ? "F" : "F'", cx - 4, cy - 12);
        }
    }

    /** Wykorzystane punkty startu + strefa wykluczenia (kwadrat o boku 2*MIN_SEP). */
    private void rysujMiejscaPrzeszle(Graphics2D g) {
        g.setFont(Motiv.schrift(Font.PLAIN, 12));
        int srodekKwadrata = (int) Math.round(OptProca.MARGINES_KWADRATOW * PXJ);
        Stroke obwodKwadrata = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                10f, new float[]{4f, 4f}, 0f);
        Color c = Motiv.GRUEN;                       // trafione starty: zielone kwadraty
        for (Point2D.Double odstrzaly : m.wystrzalyPrzeszle) {
            int cx = sx(odstrzaly.x), cy = sy(odstrzaly.y);
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 45));
            g.fillRect(cx - srodekKwadrata, cy - srodekKwadrata, 2 * srodekKwadrata, 2 * srodekKwadrata);
            g.setColor(c);
            g.setStroke(obwodKwadrata);
            g.drawRect(cx - srodekKwadrata, cy - srodekKwadrata, 2 * srodekKwadrata, 2 * srodekKwadrata);
            g.setStroke(new BasicStroke(1f));

            Polygon strefaOdstrzalu = new Polygon(new int[]{cx, cx + 6, cx, cx - 6},
                    new int[]{cy - 6, cy, cy + 6, cy}, 4);
            g.fill(strefaOdstrzalu);
            g.setColor(new Color(0, 100, 72));
            g.drawString(String.format("(%.0f, %.0f)", odstrzaly.x, odstrzaly.y), cx + 8, cy - 8);
        }
    }

    private void rysujSoczewke(Graphics2D g) {
        int krawedzH = sy(OptProca.POLOWA_SOCZEWKI_ROZMIARU), krawedzL = sy(-OptProca.POLOWA_SOCZEWKI_ROZMIARU), cx = sx(0), wybrzuszenie = 14;
        Path2D soczewa = new Path2D.Double();
        soczewa.moveTo(cx, krawedzH);
        soczewa.quadTo(cx + wybrzuszenie * 2, (krawedzH + krawedzL) / 2.0, cx, krawedzL);
        soczewa.quadTo(cx - wybrzuszenie * 2, (krawedzH + krawedzL) / 2.0, cx, krawedzH);
        g.setColor(new Color(86, 180, 233, 110));
        g.fill(soczewa);
        g.setColor(Motiv.BLAU);
        g.setStroke(new BasicStroke(2f));
        g.draw(soczewa);
        g.setStroke(new BasicStroke(1f));
    }

    private void rysujCel(Graphics2D g) {
        int sciezkaBeama = (int) (OptProca.TOR_POCISKU * PXJ);
        int cx = sx(m.do_celu.x), cy = sy(m.do_celu.y);
        if (m.stan == OptProca.Stan.TRAFIONO) {
            g.setColor(new Color(0, 114, 178, 90));
            g.fillOval(cx - sciezkaBeama, cy - sciezkaBeama, 2 * sciezkaBeama, 2 * sciezkaBeama);
            g.setColor(Motiv.BLAU);
            g.setStroke(new BasicStroke(3f));
            g.drawOval(cx - sciezkaBeama, cy - sciezkaBeama, 2 * sciezkaBeama, 2 * sciezkaBeama);
            g.drawLine(cx - 4, cy, cx - 1, cy + 4);
            g.drawLine(cx - 1, cy + 4, cx + 5, cy - 4);
            g.setStroke(new BasicStroke(1f));
        } else {
            g.setColor(new Color(213, 94, 0, 90));
            g.fillOval(cx - sciezkaBeama, cy - sciezkaBeama, 2 * sciezkaBeama, 2 * sciezkaBeama);
            g.setColor(Motiv.ZINNOBER);
            g.drawOval(cx - sciezkaBeama, cy - sciezkaBeama, 2 * sciezkaBeama, 2 * sciezkaBeama);
            g.fillOval(cx - 2, cy - 2, 4, 4);
        }
    }


    private void rysujNico(Graphics2D g) {
        double nachylenie = Math.tan(Math.toRadians(m.alfDzialo));
        double xDokad = getWidth() / 2.0 / PXJ;
        double yWzglSoczewki = m.hdzialo + m.dDzialo * nachylenie;
        double yDokad = m.hdzialo + (m.dDzialo + xDokad) * nachylenie;
        float[] dash = {9f, 6f};

        g.setColor(new Color(128, 50, 170, 150));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
        g.drawLine(sx(-m.dDzialo), sy(m.hdzialo), sx(0), sy(yWzglSoczewki));

        g.setColor(Motiv.VIOLETT);
        g.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
        g.drawLine(sx(0), sy(yWzglSoczewki), sx(xDokad), sy(yDokad));
        g.setStroke(new BasicStroke(1f));
    }

    private void rysujDzialo(Graphics2D g) {
        int xLufa = sx(-m.dDzialo), yLufa = sy(m.hdzialo);
        boolean blocked = m.czyZaBliskoStrzal();

        AffineTransform old = g.getTransform();
        g.translate(xLufa, yLufa);
        g.rotate(-Math.toRadians(m.alfDzialo));
        g.setColor(Motiv.ZIEGEL);
        g.fillRoundRect(-48, -8, 32, 16, 6, 6);
        g.setColor(Motiv.ORANGE);
        g.fillRect(-18, -3, 18, 6);
        g.setTransform(old);


        if (!m.trzyma() && !podglad_toru) {
            Point hPunkt = punktObrotu();
            g.setColor(new Color(230, 159, 0, 150));
            g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[]{5f, 5f}, 0f));
            g.drawLine(xLufa, yLufa, hPunkt.x, hPunkt.y);
            g.setStroke(new BasicStroke(1f));
            g.setColor(Motiv.ORANGE);
            g.fillOval(hPunkt.x - 6, hPunkt.y - 6, 12, 12);
            g.setColor(Color.WHITE);
            g.drawOval(hPunkt.x - 6, hPunkt.y - 6, 12, 12);
        }


        Color czyCeluje = blocked ? Motiv.ZINNOBER : Motiv.ORANGE;
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(4.5f));
        g.drawOval(xLufa - 6, yLufa - 6, 12, 12);
        g.setColor(czyCeluje);
        g.setStroke(new BasicStroke(2f));
        g.drawOval(xLufa - 6, yLufa - 6, 12, 12);
        g.drawLine(xLufa - 12, yLufa, xLufa - 3, yLufa);
        g.drawLine(xLufa + 3, yLufa, xLufa + 12, yLufa);
        g.drawLine(xLufa, yLufa - 12, xLufa, yLufa - 3);
        g.drawLine(xLufa, yLufa + 3, xLufa, yLufa + 12);
        g.setStroke(new BasicStroke(1f));

        g.setFont(Motiv.schrift(Font.BOLD, 13));
        String wspolDziala = String.format("start (%d, %d)", -m.dDzialo, m.hdzialo);
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(wspolDziala);
        int ly = yLufa - 42;
        if (ly < 16) {
            ly = yLufa + 50;
        }
        g.setColor(new Color(255, 255, 255, 220));
        g.fillRect(xLufa - tw / 2 - 3, ly - fm.getAscent(), tw + 6, fm.getHeight());
        g.setColor(czyCeluje.darker());
        g.drawString(wspolDziala, xLufa - tw / 2, ly);
    }

    private void rysujBeam(Graphics2D g) {
        if (m.p0 == null) return;
        g.setColor(Motiv.ORANGE);
        g.setStroke(new BasicStroke(2.5f));

        double trasa = Math.min(m.przemierzon, m.doSoczewki);
        Point2D.Double a = lerp(m.p0, m.p1, trasa / m.doSoczewki);
        g.drawLine(sx(m.p0.x), sy(m.p0.y), sx(a.x), sy(a.y));
        Point2D.Double wskaznikBeama = a;

        if (m.przemierzon > m.doSoczewki) {
            Point2D.Double b = lerp(m.p1, m.p2, (m.przemierzon - m.doSoczewki) / m.odSoczewki);
            g.drawLine(sx(m.p1.x), sy(m.p1.y), sx(b.x), sy(b.y));
            wskaznikBeama = b;
        }
        g.setStroke(new BasicStroke(1f));

        g.setColor(Motiv.GELB);
        g.fillOval(sx(wskaznikBeama.x) - 5, sy(wskaznikBeama.y) - 5, 10, 10);
        g.setColor(Motiv.ORANGE);
        g.drawOval(sx(wskaznikBeama.x) - 5, sy(wskaznikBeama.y) - 5, 10, 10);
    }

    private static Point2D.Double lerp(Point2D.Double a, Point2D.Double b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Point2D.Double(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t);
    }
}