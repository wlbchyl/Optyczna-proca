import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Model gry „Optyczna proca”: stan, reguły i fizyka (cienka soczewka skupiająca).
 * Nie zawiera kodu graficznego. Pola są do odczytu przez widok; zmieniać je wolno wyłącznie metodami modelu.
 *
 * Fizyka (skan optyki_liczenie.pdf):
 *   1) a = (y0 - yd) / (0 - xd) = tg(alfa)          nachylenie promienia padającego
 *   2) m = -y0/f + a                                 nachylenie promienia po soczewce
 *   3) m = (yc - y0) / xc                            warunek przejścia przez cel (xc, yc)
 */
public class OptProca {

    public enum Stan {CELUJE, PROPAGACJA, TRAFIONO, PUDLO}

    public enum Tryb {
        LOSOWY("Tryb losowy"), TRENING("Tryb treningowy");
        public final String opis;
        Tryb(String opis) { this.opis = opis; }
    }

    public static final double X_MAX = 100;
    public static final double Y_MAX = 56;
    public static final double POLOWA_SOCZEWKI_ROZMIARU = 45;        // połowa rozmiaru soczewki
    public static final double TOR_POCISKU = 2.0;      // margines błędu celu
    public static final double PREDKOSC = 1.5;           // jednostek na krok animacji
    public static final double MARGINES_KWADRATOW = 5.0;         // minimalny dystans między punktami startu (tryb losowy)

    // ogniskowa
    public static final int F_MIN = 5, F_MAX = 95;                    // zakres ręczny (tryb treningowy / wpisywanie)
    public static final int LOS_F_MIN = 15, LOS_F_MAX = 60;         // zakres losowania
    // cel
    public static final int TX_MIN = 5, TX_MAX = 95, TY_MIN = -50, TY_MAX = 50;
    public static final int LOS_TX_MIN = 10, LOS_TX_MAX = 90, LOS_TY_MIN = -40, LOS_TY_MAX = 40;
    // działo
    public static final int H_MIN = -50, H_MAX = 50;
    public static final int D_MIN = 10, D_MAX = 85;
    public static final int ALFA_MIN = -85, ALFA_MAX = 85;

    public static final String zleWspol =
            "Za blisko wykorzystanego startu – zmień x lub y o co najmniej 5.";

    private final Random rnd = new Random();
    private final List<Runnable> nasluchajki = new ArrayList<>();

    /** Wynik zakończonej tury trybu losowego (do porównywania postępów). */
    public static final class wynikRundy {
        public final int lp, trafienia, focale, tx, ty;
        wynikRundy(int lp, int trafienia, int focale, int tx, int ty) {
            this.lp = lp; this.trafienia = trafienia; this.focale = focale; this.tx = tx; this.ty = ty;
        }
    }

    // ---- stan ----
    public Tryb tryb = Tryb.LOSOWY;
    public Stan stan = Stan.CELUJE;
    public boolean sacrumWartosci = false;                // true: „Nowa tura” nie losuje celu i ogniskowej
    public Point2D.Double do_celu;
    public int foc;                                  // ogniskowa - liczba całkowita
    public int hdzialo = 0, dDzialo = 50, alfDzialo = 0;   // wysokość, odległość od soczewki, kąt (stopnie)
    public int trafienia = 0;                               // trafienia w bieżącej rozgrywce (tylko tryb losowy)
    public final List<Point2D.Double> wystrzalyPrzeszle = new ArrayList<>();
    public final List<wynikRundy> latopisarstwo = new ArrayList<>();   // zakończone tury trybu losowego
    private boolean minion = false;

    public Point2D.Double p0, p1, p2;                  // start -> soczewka -> koniec toru
    public double doSoczewki, odSoczewki, przemierzon;
    public boolean minalSoczewke, trafionoo;
    public double odlegloscOmylki;

    public OptProca() {
        wylosujCel();
    }

    public void addListener(Runnable r) { nasluchajki.add(r); }

    private void czyZmiana() { for (Runnable r : nasluchajki) r.run(); }

    private static int ogranicznik(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }


    private void wylosujCel() {
        do_celu = new Point2D.Double(
                LOS_TX_MIN + rnd.nextInt(LOS_TX_MAX - LOS_TX_MIN + 1),
                LOS_TY_MIN + rnd.nextInt(LOS_TY_MAX - LOS_TY_MIN + 1));
        foc = LOS_F_MIN + rnd.nextInt(LOS_F_MAX - LOS_F_MIN + 1);
    }


    private void minioneTury(boolean zapisDoLatopisu) {
        if (tryb != Tryb.LOSOWY || minion || (!zapisDoLatopisu && trafienia == 0)) return;
        latopisarstwo.add(new wynikRundy(latopisarstwo.size() + 1, trafienia, foc, (int) do_celu.x, (int) do_celu.y));
        minion = true;
    }


    public int najwiecejTrafien() {
        int naj = tryb == Tryb.LOSOWY ? trafienia : 0;
        for (wynikRundy r : latopisarstwo) naj = Math.max(naj, r.trafienia);
        return naj;
    }

    public void odswiezWidok() { czyZmiana(); }

    private void zresetujRunde() {
        minioneTury(false);
        minion = false;
        stan = Stan.CELUJE;
        wyczyscTor();
        wystrzalyPrzeszle.clear();
        trafienia = 0;
    }

    private void wyczyscTor() { p0 = p1 = p2 = null; trafionoo = false; }


    public void nowaTura() {
        if (tryb == Tryb.LOSOWY && !sacrumWartosci) wylosujCel();
        zresetujRunde();
        czyZmiana();
    }

    public void losujWartosci() {
        if (tryb != Tryb.TRENING) return;
        wylosujCel();
        zresetujRunde();
        czyZmiana();
    }

    public void wybierzTryb(Tryb nowyTryb) {
        if (nowyTryb == tryb) return;
        minioneTury(false);
        tryb = nowyTryb;
        if (tryb == Tryb.LOSOWY && !sacrumWartosci) wylosujCel();
        zresetujRunde();
        czyZmiana();
    }

    public void sakralizacjaWartosci(boolean zsakralizowan) {
        if (zsakralizowan == sacrumWartosci) return;
        sacrumWartosci = zsakralizowan;
        czyZmiana();
    }


    public void ustawWartosci(int f, int tx, int ty) {
        if (tryb != Tryb.TRENING) return;
        foc = ogranicznik(f, F_MIN, F_MAX);
        do_celu = new Point2D.Double(ogranicznik(tx, TX_MIN, TX_MAX), ogranicznik(ty, TY_MIN, TY_MAX));
        zresetujRunde();
        czyZmiana();
    }

    public void setFoc(int f) {
        if (tryb != Tryb.TRENING || stan == Stan.PROPAGACJA) return;
        f = ogranicznik(f, F_MIN, F_MAX);
        if (f == foc) return;
        foc = f;
        stan = Stan.CELUJE;
        wyczyscTor();
        czyZmiana();
    }

    public void setTarget(int x, int y) {
        if (tryb != Tryb.TRENING || stan == Stan.PROPAGACJA) return;
        x = ogranicznik(x, TX_MIN, TX_MAX);
        y = ogranicznik(y, TY_MIN, TY_MAX);
        if (x == do_celu.x && y == do_celu.y) return;
        do_celu = new Point2D.Double(x, y);
        stan = Stan.CELUJE;
        wyczyscTor();
        czyZmiana();
    }


    public boolean trzyma() {
        return stan == Stan.PROPAGACJA || (tryb == Tryb.LOSOWY && stan == Stan.PUDLO);
    }

    public void ustawDzialo(int h, int d, int alfa) {
        if (trzyma()) return;
        h = ogranicznik(h, H_MIN, H_MAX);
        d = ogranicznik(d, D_MIN, D_MAX);
        alfa = ogranicznik(alfa, ALFA_MIN, ALFA_MAX);
        if (h == hdzialo && d == dDzialo && alfa == alfDzialo) return;
        hdzialo = h; dDzialo = d; alfDzialo = alfa;
        if (stan == Stan.TRAFIONO || stan == Stan.PUDLO) { stan = Stan.CELUJE; wyczyscTor(); }
        czyZmiana();
    }


    public boolean czyZaBliskoStrzal() {
        if (tryb != Tryb.LOSOWY) return false;
        double x = -dDzialo, y = hdzialo;
        for (Point2D.Double u : wystrzalyPrzeszle) {
            if (Math.abs(u.x - x) < MARGINES_KWADRATOW && Math.abs(u.y - y) < MARGINES_KWADRATOW) return true;
        }
        return false;
    }

    public boolean gotowStrzelac() {
        return !trzyma() && !czyZaBliskoStrzal();
    }


    public void ognia() {
        if (!gotowStrzelac()) return;
        double wspolKierunk = Math.tan(Math.toRadians(alfDzialo));
        double y0 = hdzialo + dDzialo * wspolKierunk;
        p0 = new Point2D.Double(-dDzialo, hdzialo);
        p1 = new Point2D.Double(0, y0);

        minalSoczewke = Math.abs(y0) > POLOWA_SOCZEWKI_ROZMIARU;
        double nowyWspolKier = wspolKierunk;
        if (!minalSoczewke) {
            nowyWspolKier = wspolKierunk - y0 / foc;
        }
        p2 = new Point2D.Double(X_MAX, y0 + nowyWspolKier * X_MAX);

        doSoczewki = p0.distance(p1);
        odSoczewki = p1.distance(p2);
        przemierzon = 0;

        odlegloscOmylki = Line2D.ptSegDist(p1.x, p1.y, p2.x, p2.y, do_celu.x, do_celu.y);
        trafionoo = !minalSoczewke && odlegloscOmylki <= TOR_POCISKU;

        stan = Stan.PROPAGACJA;
        czyZmiana();
    }

    public boolean kontynuuj() {
        if (stan != Stan.PROPAGACJA) return true;
        przemierzon += PREDKOSC;
        boolean czyKoniecLotu = przemierzon >= doSoczewki + odSoczewki;
        if (czyKoniecLotu) {
            przemierzon = doSoczewki + odSoczewki;
            if (trafionoo) {
                if (tryb == Tryb.LOSOWY) {
                    wystrzalyPrzeszle.add(new Point2D.Double(-dDzialo, hdzialo));   // zapamiętaj wykorzystany start
                    trafienia++;
                }
                stan = Stan.TRAFIONO;
            } else {
                stan = Stan.PUDLO;
                minioneTury(true);                                    // pudło kończy rozgrywkę
            }
        }
        czyZmiana();
        return czyKoniecLotu;
    }


    private double licznikWskaz() { return (do_celu.y - hdzialo) / do_celu.x + (double) hdzialo / foc; }

    private double mianownikWskaz() { return 1 - (double) dDzialo / foc + dDzialo / do_celu.x; }

    /**
     * Z równań 2 i 3 skanu (m = a - y0/f = (yc - y0)/xc, y0 = yd + a*d):
     * a = [ (yc - yd)/xc + yd/f ] / [ 1 - d/f + d/xc ],  d = -xd.
     * Zwraca kąt w pełnych stopniach lub null, gdy z bieżącego startu nie ma (jednoznacznego) rozwiązania.
     */
    public Integer wskazKat() {
        double mianoo = mianownikWskaz();
        if (Math.abs(mianoo) < 1e-9) return null;
        double a = licznikWskaz() / mianoo;
        double y0 = hdzialo + a * dDzialo;
        double ang = Math.toDegrees(Math.atan(a));
        if (Math.abs(y0) > POLOWA_SOCZEWKI_ROZMIARU || ang < ALFA_MIN || ang > ALFA_MAX) return null;
        return (int) Math.round(ang);
    }

    public String wskazowkaKomun() {
        double num = licznikWskaz(), mianoo = mianownikWskaz();
        if (Math.abs(mianoo) < 1e-9) {
            if (Math.abs(num) < 1e-9) {
                return "Start leży w położeniu sprzężonym z celem (1/d + 1/xc = 1/f) –\n"
                        + "trafia każdy kąt, o ile promień przechodzi przez soczewkę.";
            }
            return "Z tego startu nie da się trafić w cel\n(mianownik wzoru na a jest równy 0).";
        }
        double a = num / mianoo;
        double y0 = hdzialo + a * dDzialo;
        double kat = Math.toDegrees(Math.atan(a));
        String s = String.format("Start (%d, %d), cel (%.0f, %.0f), f = %d\n\na = %.4f   =>   alfa = %.2f°\ny0 = %.2f (wysokość na soczewce)",
                -dDzialo, hdzialo, do_celu.x, do_celu.y, foc, a, kat, y0);
        if (Math.abs(y0) > POLOWA_SOCZEWKI_ROZMIARU) s += "\n\nPromień mija soczewkę – wybierz inny start.";
        else if (kat < ALFA_MIN || kat > ALFA_MAX) s += "\n\nKąt poza zakresem działa – wybierz inny start.";
        return s;
    }


    public boolean pozor() { return stan == Stan.CELUJE && czyZaBliskoStrzal(); }

    public String opiszStan() {
        boolean rezultat = tryb == Tryb.LOSOWY;
        switch (stan) {
            case PROPAGACJA:
                return "Foton leci...";
            case TRAFIONO:
                return rezultat
                        ? "✓ Trafiono w cel! (trafień: " + trafienia + "). Znajdź kolejną pozycję – start różny o co najmniej 5 w x lub y."
                        : "✓ Trafiono w cel!";
            case PUDLO: {
                String powod = minalSoczewke
                        ? "foton minął soczewkę"
                        : String.format("foton minął cel w odległości %.1f", odlegloscOmylki);
                return rezultat
                        ? "✗ Pudło – " + powod + ". Koniec rozgrywki (trafień: " + trafienia + "). Naciśnij „Nowa tura”."
                        : "✗ Pudło – " + powod + ". Zmień ustawienia i strzel ponownie.";
            }
            default:
                if (czyZaBliskoStrzal()) return zleWspol;
                if (!rezultat) return "Tryb treningowy: przeciągaj działo, cel i ogniska, potem „Zatwierdź strzał”.";
                if (trafienia == 0) return "Ustaw działo myszą i naciśnij „Zatwierdź strzał”.";
                return "Znajdź nową trasę: start różny o co najmniej 5 w x lub y od poprzednich.";
        }
    }
}