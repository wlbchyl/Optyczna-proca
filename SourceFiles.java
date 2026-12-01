import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Pliki źródłowe projektu (skan obliczeń, prezentacja) otwierane z menu „Źródła”.
 *
 * Szukanie pliku, w kolejności:
 *   1) ścieżka wskazana wcześniej przez użytkownika (zapamiętana w Preferences),
 *   2) katalogi projektu: ./zrodla, ., ./src, ./resources, ./src/zrodla (względem katalogu uruchomienia),
 *   3) zasób w classpath /zrodla/NAZWA (np. wewnątrz pliku JAR - kopiowany do katalogu tymczasowego).
 * Jeśli nic nie znaleziono, program proponuje wskazanie pliku ręcznie.
 *
 * PDF i inne dokumenty otwiera przeglądarka systemowa (java.awt.Desktop); obrazy (PNG/JPG/GIF/BMP) są
 * pokazywane w oknie programu.
 */
public final class SourceFiles {

    public static final class Source {
        public final String tytul, nazwaPliku;
        Source(String title, String fileName) { this.tytul = title; this.nazwaPliku = fileName; }
    }

    public static final List<Source> KNOWN = List.of(
            new Source("Skan obliczeń (geometria analityczna)", "optyki_liczenie.pdf"),
            new Source("Prezentacja projektu", "prezentacja1_wchylewski-4.pdf"));

    private static final String[] DIRS = {"zrodla", ".", "src", "resources", "src/zrodla"};
    private static final Preferences PREFS = Preferences.userNodeForPackage(SourceFiles.class);

    private SourceFiles() { }

    /** Zwraca znaleziony plik albo null. */
    public static File find(String fileName) {
        String saved = PREFS.get("path." + fileName, null);
        if (saved != null && new File(saved).isFile()) return new File(saved);

        for (String d : DIRS) {
            File f = new File(d, fileName);
            if (f.isFile()) return f;
        }

        try (InputStream in = SourceFiles.class.getResourceAsStream("/zrodla/" + fileName)) {
            if (in != null) {
                File tmp = new File(System.getProperty("java.io.tmpdir"), "optyczna_proca_" + fileName);
                Files.copy(in, tmp.toPath(), StandardCopyOption.REPLACE_EXISTING);
                tmp.deleteOnExit();
                return tmp;
            }
        } catch (IOException ignored) {
            // przejdź do ręcznego wskazania pliku
        }
        return null;
    }

    /** Otwiera znany plik źródłowy; gdy go nie ma - pyta o lokalizację i zapamiętuje ją. */
    public static void open(Component parent, Source s) {
        File f = find(s.nazwaPliku);
        if (f == null) {
            int r = JOptionPane.showConfirmDialog(parent,
                    "Nie znaleziono pliku „" + s.nazwaPliku + "”.\n"
                            + "Umieść go w folderze „zrodla” obok programu albo wskaż go teraz.\n\n"
                            + "Czy chcesz wskazać plik ręcznie?",
                    s.tytul, JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (r != JOptionPane.YES_OPTION) return;
            f = choose(parent);
            if (f == null) return;
            PREFS.put("path." + s.nazwaPliku, f.getAbsolutePath());
        }
        openFile(parent, f);
    }

    /** „Otwórz inny plik…”: dowolny PDF lub obraz. */
    public static void openAny(Component parent) {
        File f = choose(parent);
        if (f != null) openFile(parent, f);
    }

    public static void openFile(Component parent, File f) {
        String n = f.getName().toLowerCase();
        if (n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".gif") || n.endsWith(".bmp")) {
            showImage(parent, f);
            return;
        }
        final File file = f;
        new Thread(() -> {
            try {
                if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    throw new UnsupportedOperationException("system nie udostępnia otwierania plików z poziomu Javy");
                }
                Desktop.getDesktop().open(file);
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(parent,
                        "Nie udało się otworzyć pliku:\n" + file.getAbsolutePath() + "\n(" + ex.getMessage() + ")",
                        "Błąd", JOptionPane.ERROR_MESSAGE));
            }
        }, "open-source-file").start();
    }

    private static File choose(Component parent) {
        JFileChooser fc = new JFileChooser(new File("."));
        fc.setDialogTitle("Wskaż plik źródłowy");
        fc.setFileFilter(new FileNameExtensionFilter("PDF i obrazy (*.pdf, *.png, *.jpg, *.gif, *.bmp)",
                "pdf", "png", "jpg", "jpeg", "gif", "bmp"));
        return fc.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION ? fc.getSelectedFile() : null;
    }

    private static void showImage(Component parent, File f) {
        try {
            BufferedImage img = ImageIO.read(f);
            if (img == null) throw new IOException("nieobsługiwany format obrazu");
            Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
            double k = Math.min(1.0, Math.min(scr.width * 0.85 / img.getWidth(), scr.height * 0.80 / img.getHeight()));
            Image scaled = img.getScaledInstance(Math.max(1, (int) (img.getWidth() * k)),
                    Math.max(1, (int) (img.getHeight() * k)), Image.SCALE_SMOOTH);
            JDialog d = new JDialog(SwingUtilities.getWindowAncestor(parent), f.getName(), Dialog.ModalityType.MODELESS);
            d.add(new JScrollPane(new JLabel(new ImageIcon(scaled))));
            d.pack();
            d.setLocationRelativeTo(parent);
            d.setVisible(true);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(parent, "Nie udało się wczytać obrazu:\n" + ex.getMessage(),
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }
}