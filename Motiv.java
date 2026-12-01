import java.awt.*;


public final class Motiv {
    public static final Color BLAU = new Color(0, 114, 178);        // soczewka, ogniska, trafienie
    public static final Color ORANGE = new Color(230, 159, 0);      // foton, działo, uchwyt kąta
    public static final Color ZINNOBER = new Color(213, 94, 0);   // cel, pudło, ostrzeżenie
    public static final Color GRUEN = new Color(0, 158, 115);       // wykorzystane punkty startu
    public static final Color VIOLETT = new Color(128, 50, 170);    // tor bez soczewki
    public static final Color GELB = new Color(240, 228, 66);     // głowica fotonu
    public static final Color GETROFFEN = new Color(0, 90, 160);
    public static final Color SCHIESSFEHLER = new Color(170, 65, 0);

    public static final Color HIMMEL = new Color(86, 180, 233);
    public static final Color DUNKLER_HIMMEL = new Color(0, 100, 150);
    public static final Color GOLDEN = new Color(160, 115, 0);
    public static final Color DUNKELGRUEN = new Color(0, 110, 80);
    public static final Color DUNKELVIOLETT = new Color(100, 40, 140);
    public static final Color ZIEGEL = new Color(50, 62, 92);


    public static final Color HINTERGRUND_UNTEN = new Color(252, 242, 224);
    public static final Color HAUPTHINTERGRUND = new Color(251, 252, 255);

    private static double skala = 1.0;

    private Motiv() { }

    public static double skala() { return skala; }

    public static void skalaStellen(double s) { skala = s; }

    public static Font schrift(int anstrich, int basis) {
        return new Font("SansSerif", anstrich, (int) Math.round(basis * skala));
    }

    public static int px(int basis) { return (int) Math.round(basis * skala); }
}