import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import javax.swing.table.DefaultTableModel;


public class MenuGry extends JMenuBar {

    private final OptProca op;
    private final JFrame katalog;
    private final JRadioButtonMenuItem losowyCel, treningowyCel;
    private final JCheckBoxMenuItem sacrumCel;
    private final JMenuItem wskazowka, wylosujCel, zdefiniujCel;

    public MenuGry(OptProca op, JFrame katalog) {
        this.op = op;
        this.katalog = katalog;
        int maskaKlawiszowa = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        JMenu gra = new JMenu("Gra");
        gra.setMnemonic(KeyEvent.VK_G);

        losowyCel = new JRadioButtonMenuItem("Tryb losowy", this.op.tryb == OptProca.Tryb.LOSOWY);
        treningowyCel = new JRadioButtonMenuItem("Tryb treningowy", this.op.tryb == OptProca.Tryb.TRENING);
        ButtonGroup przyciskiTrybow = new ButtonGroup();
        przyciskiTrybow.add(losowyCel);
        przyciskiTrybow.add(treningowyCel);
        losowyCel.addActionListener(e -> this.op.wybierzTryb(OptProca.Tryb.LOSOWY));
        treningowyCel.addActionListener(e -> this.op.wybierzTryb(OptProca.Tryb.TRENING));

        JMenuItem nowaRunda = new JMenuItem("Nowa tura / wyczyść tor");
        nowaRunda.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, maskaKlawiszowa));
        nowaRunda.addActionListener(e -> this.op.nowaTura());

        wylosujCel = new JMenuItem("Losuj cel i ogniskową");
        wylosujCel.addActionListener(e -> this.op.losujWartosci());

        sacrumCel = new JCheckBoxMenuItem("Stałe wartości celu w trybie losowym (z treningu)", this.op.sacrumWartosci);
        sacrumCel.addActionListener(e -> this.op.sakralizacjaWartosci(sacrumCel.isSelected()));

        zdefiniujCel = new JMenuItem("Ustaw cel i ogniskową…");
        zdefiniujCel.addActionListener(e -> jakieWartosci());

        JMenuItem latopis = new JMenuItem("Wyniki i postępy…");
        latopis.addActionListener(e -> ukazLatopis());

        JMenuItem exit = new JMenuItem("Zakończ");
        exit.addActionListener(e -> System.exit(0));

        gra.add(losowyCel);
        gra.add(treningowyCel);
        gra.addSeparator();
        gra.add(nowaRunda);
        gra.add(wylosujCel);
        gra.add(sacrumCel);
        gra.add(zdefiniujCel);
        gra.addSeparator();
        gra.add(latopis);
        gra.addSeparator();
        gra.add(exit);

        JMenu widok = new JMenu("Widok");
        widok.setMnemonic(KeyEvent.VK_W);
        ButtonGroup przyciskiWidoku = new ButtonGroup();
        String[] oCzcionkach = {"Czcionka normalna", "Czcionka duża", "Czcionka bardzo duża"};
        double[] oSkalach = {1.0, 1.25, 1.5};
        for (int i = 0; i < oCzcionkach.length; i++) {
            final double skala = oSkalach[i];
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(oCzcionkach[i], Motiv.skala() == skala);
            item.addActionListener(e -> setFontScale(skala));
            przyciskiWidoku.add(item);
            widok.add(item);
        }

        JMenu wyplywWody = new JMenu("Źródła");
        wyplywWody.setMnemonic(KeyEvent.VK_Z);
        for (SourceFiles.Source ww : SourceFiles.KNOWN) {
            JMenuItem item = new JMenuItem(ww.tytul + " (" + ww.nazwaPliku + ")");
            item.addActionListener(e -> SourceFiles.open(katalog, ww));
            wyplywWody.add(item);
        }
        wyplywWody.addSeparator();
        JMenuItem inne = new JMenuItem("Otwórz inny plik…");
        inne.addActionListener(e -> SourceFiles.openAny(katalog));
        wyplywWody.add(inne);

        JMenu pomocMenu = new JMenu("Pomoc");
        pomocMenu.setMnemonic(KeyEvent.VK_P);
        JMenuItem theory = new JMenuItem("Podstawy teoretyczne…");
        theory.addActionListener(e -> ukazTeorie());
        wskazowka = new JMenuItem("Rozwiązanie analityczne dla bieżącego startu…");
        wskazowka.addActionListener(e -> ukazWskazowke());
        JMenuItem about = new JMenuItem("O programie");
        about.addActionListener(e -> JOptionPane.showMessageDialog(katalog,
                "Optyczna proca – gra o cienkiej soczewce skupiającej\nJPWP – projekt, Wawrzyniec Chylewski 203266",
                "O programie", JOptionPane.INFORMATION_MESSAGE));
        pomocMenu.add(theory);
        pomocMenu.add(wskazowka);
        pomocMenu.addSeparator();
        pomocMenu.add(about);

        add(gra);
        add(widok);
        add(wyplywWody);
        add(pomocMenu);

        this.op.addListener(this::synchro);
        synchro();
        ustawCzcionke();
    }

    private void setFontScale(double sc) {
        Motiv.skalaStellen(sc);
        ustawCzcionke();
        op.odswiezWidok();
        katalog.pack();
    }

    private void ustawCzcionke() {
        Font f = Motiv.schrift(Font.PLAIN, 14);
        for (int i = 0; i < getMenuCount(); i++) {
            JMenu menu = getMenu(i);
            menu.setFont(f);
            for (Component c : menu.getMenuComponents()) c.setFont(f);
        }
    }

    private void ukazLatopis() {
        DefaultTableModel zapisAnnalu = new DefaultTableModel(
                new Object[]{"Tura", "Trafienia", "Ogniskowa f", "Cel (x, y)"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        int suma = 0, naj = 0;
        for (OptProca.wynikRundy r : op.latopisarstwo) {
            zapisAnnalu.addRow(new Object[]{r.lp, r.trafienia, r.focale, "(" + r.tx + ", " + r.ty + ")"});
            suma += r.trafienia;
            naj = Math.max(naj, r.trafienia);
        }
        JTable tapet = new JTable(zapisAnnalu);
        tapet.setFont(Motiv.schrift(Font.PLAIN, 14));
        tapet.getTableHeader().setFont(Motiv.schrift(Font.BOLD, 14));
        tapet.setRowHeight(Motiv.px(22));
        JScrollPane scrollownica = new JScrollPane(tapet);
        scrollownica.setPreferredSize(new Dimension(Motiv.px(440), Motiv.px(240)));

        String podsumowanie = op.latopisarstwo.isEmpty()
                ? "Brak zakończonych tur. Tura kończy się pudłem lub naciśnięciem „Nowa tura”."
                : String.format("Tur: %d,  rekord: %d,  średnia: %.2f trafień na turę",
                op.latopisarstwo.size(), naj, (double) suma / op.latopisarstwo.size());
        JLabel ramyPods = new JLabel(podsumowanie);
        ramyPods.setFont(Motiv.schrift(Font.BOLD, 14));
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.add(ramyPods, BorderLayout.NORTH);
        p.add(scrollownica, BorderLayout.CENTER);
        JOptionPane.showMessageDialog(katalog, p, "Wyniki i postępy (bieżąca sesja)", JOptionPane.PLAIN_MESSAGE);
    }

    /** Synchronizuje zaznaczenia i dostępność pozycji z modelem. */
    private void synchro() {
        losowyCel.setSelected(op.tryb == OptProca.Tryb.LOSOWY);
        treningowyCel.setSelected(op.tryb == OptProca.Tryb.TRENING);
        sacrumCel.setSelected(op.sacrumWartosci);
        sacrumCel.setEnabled(op.tryb == OptProca.Tryb.LOSOWY);
        boolean zaliTrening = op.tryb == OptProca.Tryb.TRENING;
        wskazowka.setEnabled(zaliTrening);
        wylosujCel.setEnabled(zaliTrening);
        zdefiniujCel.setEnabled(zaliTrening);
    }

    private void jakieWartosci() {
        JSpinner f = new JSpinner(new SpinnerNumberModel(op.foc, OptProca.F_MIN, OptProca.F_MAX, 1));
        JSpinner x = new JSpinner(new SpinnerNumberModel((int) op.do_celu.x, OptProca.TX_MIN, OptProca.TX_MAX, 1));
        JSpinner y = new JSpinner(new SpinnerNumberModel((int) op.do_celu.y, OptProca.TY_MIN, OptProca.TY_MAX, 1));
        JPanel p = new JPanel(new GridLayout(3, 2, 8, 6));
        p.add(new JLabel("Ogniskowa f:"));
        p.add(f);
        p.add(new JLabel("Cel – x:"));
        p.add(x);
        p.add(new JLabel("Cel – y:"));
        p.add(y);
        int r = JOptionPane.showConfirmDialog(katalog, p, "Ustaw cel i ogniskową",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r == JOptionPane.OK_OPTION) {
            op.ustawWartosci((Integer) f.getValue(), (Integer) x.getValue(), (Integer) y.getValue());
        }
    }

    private void ukazWskazowke() {
        Integer kat = op.wskazKat();
        String komunKat = op.wskazowkaKomun();
        if (kat != null) {
            Object[] wyliczono = {"Ustaw kąt " + kat + "°", "Zamknij"};
            int r = JOptionPane.showOptionDialog(katalog, komunKat, "Rozwiązanie analityczne",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, wyliczono, wyliczono[1]);
            if (r == 0) op.ustawDzialo(op.hdzialo, op.dDzialo, kat);
        } else {
            JOptionPane.showMessageDialog(katalog, komunKat, "Rozwiązanie analityczne", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void ukazTeorie() {
        String html = "<html><body style='font-family:SansSerif;font-size:13pt;width:560px'>"
                + "<h3>Cienka soczewka skupiająca – podstawy</h3>"
                + "<p><b>Równanie soczewkowe Gaussa</b> (optyka przyosiowa):<br>"
                + "1/s<sub>o</sub> + 1/s<sub>i</sub> = 1/f</p>"
                + "<p><b>Powiększenie poprzeczne:</b><br>"
                + "M<sub>T</sub> = −s<sub>i</sub>/s<sub>o</sub> = −x<sub>i</sub>/f = −f/x<sub>o</sub><br>"
                + "<i>E. Hecht, „Optyka”, PWN 2018, s. 162, 167</i></p>"
                + "<h3>Promień pod kątem – geometria analityczna</h3>"
                + "<p>Działo w punkcie (x<sub>d</sub>, y<sub>d</sub>), soczewka w płaszczyźnie x = 0, cel (x<sub>c</sub>, y<sub>c</sub>), "
                + "d = −x<sub>d</sub>.</p>"
                + "<ol>"
                + "<li>Promień padający: a = (y<sub>0</sub> − y<sub>d</sub>)/(0 − x<sub>d</sub>) = tg α<br>"
                + "<small>(w grze α &gt; 0 to strzał w górę; na skanie kąt odmierzono w dół, stąd zapis −tg α)</small></li>"
                + "<li>Promień po soczewce: m = (0 − y<sub>0</sub>)/(f − 0) + a = −y<sub>0</sub>/f + a</li>"
                + "<li>Przejście przez cel: m = (y<sub>c</sub> − y<sub>0</sub>)/x<sub>c</sub></li>"
                + "</ol>"
                + "<p>Z y<sub>0</sub> = y<sub>d</sub> + a·d oraz równości (2) i (3):<br>"
                + "<b>a = [ (y<sub>c</sub> − y<sub>d</sub>)/x<sub>c</sub> + y<sub>d</sub>/f ] / [ 1 − d/f + d/x<sub>c</sub> ]</b></p>"
                + "<p><b>Zasady w grze:</b> soczewka ma wysokość ±45; promień mijający soczewkę leci prosto "
                + "i nie może trafić w cel. Cel ma margines błędu 2. W trybie losowym kolejny start musi różnić się "
                + "od wykorzystanych o co najmniej 5 w x lub y, a rozgrywka trwa do pierwszego pudła.</p>"
                + "<h3>Przebieg edukacji</h3>"
                + "<p>Wg badań gry typu Angry Birds pomagają dzieciom przyswoić fizykę rzutu parabolicznego "
                + "<small>[C. Herodotou, „Mobile games and science learning: A comparative study of 4 and 5 years old "
                + "playing the game Angry Birds”, British Journal of Educational Technology, 2017]</small>. "
                + "Wg innych badań gry komputerowe są szczególnie ważne w nauce fizyki niematerialnej, wymykającej się "
                + "codziennej intuicji <small>[Tsita, Baziakou, Dimitracopoulou, „Serious Game Design and Evaluation: "
                + "Light Propagation and Reflection in Elementary Education”, ECGBL 2025]</small>.</p>"
                + "</body></html>";
        JEditorPane oPowadzeGry = new JEditorPane("text/html", html);
        oPowadzeGry.setEditable(false);
        oPowadzeGry.setCaretPosition(0);
        JScrollPane scrollownica = new JScrollPane(oPowadzeGry);
        scrollownica.setPreferredSize(new Dimension(620, 440));
        JOptionPane.showMessageDialog(katalog, scrollownica, "Podstawy teoretyczne", JOptionPane.PLAIN_MESSAGE);
    }
}