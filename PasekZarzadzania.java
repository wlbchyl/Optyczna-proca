import javax.swing.*;
import java.awt.*;


public class PasekZarzadzania extends JPanel {

    private final OptProca optProca;
    private final Timer czasomierz;

    private final JLabel jakaWysokosc = new JLabel();
    private final JLabel jakiDystans = new JLabel();
    private final JLabel jakiKat = new JLabel();
    private final JLabel jakiStatus = new JLabel("", SwingConstants.CENTER);
    private final JButton przyciskStrzalu = new JButton("Zatwierdź strzał");
    private final JButton przyciskNowejTury = new JButton("Nowa tura");
    private JLabel podpow;

    public PasekZarzadzania(OptProca model) {
        this.optProca = model;

        czasomierz = new Timer(16, e -> { if (optProca.kontynuuj()) ((Timer) e.getSource()).stop(); });

        setBackground(Motiv.HINTERGRUND_UNTEN);
        setLayout(new BorderLayout(12, 2));
        setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

        JPanel values = new JPanel(new GridLayout(3, 1));
        values.setOpaque(false);
        values.add(jakaWysokosc);
        values.add(jakiDystans);
        values.add(jakiKat);


        JPanel buttons = new JPanel(new GridLayout(2, 1, 0, 4));
        buttons.setOpaque(false);
        buttons.add(przyciskStrzalu);
        buttons.add(przyciskNowejTury);

        JLabel hint = new JLabel("Przeciągnij LPM działo (h, d) i pomarańczowy uchwyt (kąt α); "
                + "kółko myszy: α ±1°; przytrzymaj Q – tor fotonu bez soczewki.", SwingConstants.CENTER);
        hint.setForeground(Color.DARK_GRAY);
        this.podpow = hint;

        add(values, BorderLayout.WEST);
        add(jakiStatus, BorderLayout.CENTER);
        add(buttons, BorderLayout.EAST);
        add(hint, BorderLayout.SOUTH);

        przyciskStrzalu.addActionListener(e -> optProca.ognia());
        przyciskNowejTury.addActionListener(e -> optProca.nowaTura());

        optProca.addListener(this::odswiez);
        odswiez();
    }

    private void odswiez() {
        przyciskStrzalu.setEnabled(optProca.gotowStrzelac());
        przyciskNowejTury.setText(optProca.tryb == OptProca.Tryb.LOSOWY ? "Nowa tura" : "Wyczyść tor");

        jakaWysokosc.setText("Wysokość działa: h = " + optProca.hdzialo);
        jakiDystans.setText("Odległość działa: d = " + optProca.dDzialo);
        jakiKat.setText("Kąt nachylenia: α = " + optProca.alfDzialo + "°");

        Font czcionka = Motiv.schrift(Font.PLAIN, 14);
        for (JLabel l : new JLabel[]{jakaWysokosc, jakiDystans, jakiKat}) l.setFont(czcionka);
        jakiStatus.setFont(Motiv.schrift(Font.BOLD, 16));
        podpow.setFont(Motiv.schrift(Font.PLAIN, 12));
        jakaWysokosc.setForeground(Motiv.GOLDEN);
        jakiDystans.setForeground(Motiv.DUNKLER_HIMMEL);
        jakiKat.setForeground(Motiv.DUNKELVIOLETT);
        przyciskStrzalu.setBackground(Motiv.BLAU);
        przyciskStrzalu.setForeground(Color.WHITE);
        przyciskStrzalu.setOpaque(true);
        przyciskNowejTury.setBackground(Motiv.ORANGE);
        przyciskNowejTury.setForeground(Color.BLACK);
        przyciskNowejTury.setOpaque(true);
        przyciskStrzalu.setFont(czcionka);
        przyciskNowejTury.setFont(czcionka);

        Color infobarwa = Color.DARK_GRAY;
        if (optProca.stan == OptProca.Stan.TRAFIONO) infobarwa = Motiv.GETROFFEN;
        else if (optProca.stan == OptProca.Stan.PUDLO || optProca.pozor()) infobarwa = Motiv.SCHIESSFEHLER;
        jakiStatus.setForeground(infobarwa);
        jakiStatus.setText("<html><div style='width:" + Motiv.px(380) + "px;text-align:center'>" + optProca.opiszStan() + "</div></html>");

        if (optProca.stan == OptProca.Stan.PROPAGACJA && !czasomierz.isRunning()) czasomierz.start();
    }
}