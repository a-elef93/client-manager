package io.github.aelef93.licenses;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;

public final class Main {
    private Main() {}
    public static void main(String[] args) {
        boolean demo = Arrays.asList(args).contains("--demo");
        configureTheme();
        SwingUtilities.invokeLater(() -> {
            try {
                String url;
                if (demo) url = "jdbc:h2:mem:demo";
                else {
                    Path folder = Path.of(System.getProperty("license.manager.dataDir", "data")).toAbsolutePath();
                    Files.createDirectories(folder);
                    url = "jdbc:h2:file:" + folder.resolve("licenses");
                }
                LicenseRepository repo = new LicenseRepository(url);
                if (demo) DemoData.seed(repo, LocalDate.now());
                JFrame frame = new JFrame("License Desk" + (demo ? " · Demo" : ""));
                LicenseDesk desk = new LicenseDesk(repo, Clock.systemDefaultZone(), demo);
                frame.setContentPane(desk);
                frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
                frame.addWindowListener(new WindowAdapter() {
                    @Override public void windowClosing(WindowEvent e) {
                        try { repo.close(); desk.stop(); frame.dispose(); }
                        catch (Exception ex) { JOptionPane.showMessageDialog(frame, ex.getMessage(), "Could not close database", JOptionPane.ERROR_MESSAGE); }
                    }
                });
                frame.setMinimumSize(new Dimension(1050, 680));
                frame.setSize(1240, 800); frame.setLocationRelativeTo(null); frame.setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null, "Could not open License Desk.\n" + ex.getMessage(), "Startup error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
    static void configureTheme() {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font("SansSerif", Font.PLAIN, 13));
        UIManager.put("Component.arc", 12); UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.focusColor", new Color(102, 151, 199));
        UIManager.put("Table.selectionBackground", new Color(222, 236, 249));
        UIManager.put("Table.selectionForeground", new Color(34, 58, 82));
    }
}
