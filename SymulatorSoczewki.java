import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * Gra „Optyczna proca”: strzelanie fotonami przez cienką soczewkę skupiającą.
 * Ustaw (przeciągając LPM) wysokość, odległość od soczewki i kąt działa tak, aby foton trafił w cel.
 *
 * Tryb losowy:      losowane są ogniskowa i cel; po trafieniu szukasz kolejnej pozycji (start różny o >= 5
 *                   w x lub y), rozgrywka trwa do pierwszego pudła, potem tylko „Nowa tura”.
 * Tryb treningowy:  przeciągasz także ogniska i cel; trafienia nie są zliczane; edytować można po każdym strzale.
 * Menu:             Gra (tryby, wartości celu), Źródła (skan obliczeń, prezentacja), Pomoc (teoria, podpowiedź).
 *
 * Klasy: LensGame (uruchomienie), GameModel (stan i reguły), GamePanel (rysowanie i mysz),
 *        ControlPanel (dolny pasek), HeaderPanel (górny pasek), GameMenu (menu), SourceFiles (pliki źródłowe).
 *
 * Pliki źródłowe (PDF) umieść w folderze „zrodla” w katalogu uruchomienia programu.
 *
 * Kompilacja:   javac -encoding UTF-8 *.java
 * Uruchomienie: java LensGame
 */
public class SymulatorSoczewki {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            OptProca model = new OptProca();
            GamePanel gamePanel = new GamePanel(model);
            HeaderPanel header = new HeaderPanel(model);
            PasekZarzadzania controls = new PasekZarzadzania(model);

            JFrame frame = new JFrame("Optyczna proca");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());
            frame.setJMenuBar(new MenuGry(model, frame));
            frame.add(header, BorderLayout.NORTH);
            frame.add(gamePanel, BorderLayout.CENTER);
            frame.add(controls, BorderLayout.SOUTH);
            frame.setResizable(false);          // stały rozmiar okna = stały zakres współrzędnych

            // klawisz Q działa niezależnie od tego, który komponent ma fokus
            KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
                if (e.getKeyCode() == KeyEvent.VK_Q) {
                    if (e.getID() == KeyEvent.KEY_PRESSED) gamePanel.czyPodgladToru(true);
                    else if (e.getID() == KeyEvent.KEY_RELEASED) gamePanel.czyPodgladToru(false);
                }
                return false;
            });
            // utrata fokusu okna przy wciśniętym Q nie może zostawić podświetlonego toru
            frame.addWindowFocusListener(new WindowAdapter() {
                @Override public void windowLostFocus(WindowEvent e) { gamePanel.czyPodgladToru(false); }
            });

            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}