import javax.swing.*;
import java.awt.*;

/**
 * Górny pasek wg szkicu (2 wiersze x 3 kolumny):
 * „Optyczna proca” | tryb | ogniskowa  //  rekord | ilość trafień | współrzędne celu.
 */
public class HeaderPanel extends JPanel {

    private final OptProca op;
    private final JLabel titleLabel = new JLabel("Optyczna proca");
    private final JLabel modeLabel = new JLabel();
    private final JLabel focalLabel = new JLabel();
    private final JLabel bestLabel = new JLabel();
    private final JLabel hitsLabel = new JLabel();
    private final JLabel targetLabel = new JLabel();

    public HeaderPanel(OptProca op) {
        this.op = op;
        setBackground(Motiv.HAUPTHINTERGRUND);
        setLayout(new GridLayout(2, 3, 24, 2));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));

        add(titleLabel);
        add(modeLabel);
        add(focalLabel);
        add(bestLabel);
        add(hitsLabel);
        add(targetLabel);

        this.op.addListener(this::refresh);
        refresh();
    }

    private void refresh() {
        boolean random = op.tryb == OptProca.Tryb.LOSOWY;

        titleLabel.setFont(Motiv.schrift(Font.BOLD | Font.ITALIC, 20));
        for (JLabel l : new JLabel[]{modeLabel, focalLabel, bestLabel, hitsLabel, targetLabel}) {
            l.setFont(Motiv.schrift(Font.BOLD, 14));
        }

        titleLabel.setForeground(Motiv.BLAU);
        modeLabel.setForeground(random ? Motiv.BLAU : Motiv.DUNKELGRUEN);
        focalLabel.setForeground(Motiv.DUNKLER_HIMMEL);
        bestLabel.setForeground(Motiv.GOLDEN);
        targetLabel.setForeground(Motiv.SCHIESSFEHLER);
        modeLabel.setText("Tryb: " + (random ? "losowy" : "treningowy") + (random && op.sacrumWartosci ? " (cel stały)" : ""));
        focalLabel.setText("Ogniskowa: f = " + op.foc);
        bestLabel.setText(random ? "Rekord (trafień w turze): " + op.najwiecejTrafien() : "");
        hitsLabel.setText(random ? "Ilość trafień: " + op.trafienia : "Ilość trafień: nie jest zliczana");
        hitsLabel.setForeground(random ? Motiv.GETROFFEN : Motiv.DUNKELGRUEN);
        targetLabel.setText(String.format("Współrz. celu: (%.0f, %.0f)", op.do_celu.x, op.do_celu.y));
    }
}