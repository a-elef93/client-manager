package io.github.aelef93.licenses;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.*;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Renders the actual Swing panel using fictional data; no screen capture permissions required. */
public final class Preview {
    public static void main(String[] args) throws Exception {
        Main.configureTheme();
        try (var repo = new LicenseRepository("jdbc:h2:mem:preview")) {
            Clock clock = Clock.fixed(Instant.parse("2026-11-27T12:00:00Z"), ZoneOffset.UTC);
            DemoData.seed(repo, LocalDate.now(clock));
            SwingUtilities.invokeAndWait(() -> {
                LicenseDesk panel = null;
                try {
                    panel = new LicenseDesk(repo, clock, true); panel.setSize(1280, 800); layout(panel);
                    BufferedImage image = new BufferedImage(1280, 800, BufferedImage.TYPE_INT_RGB);
                    Graphics2D g = image.createGraphics(); panel.printAll(g); g.dispose();
                    Path path = Path.of(args.length == 0 ? "docs/screenshot.png" : args[0]);
                    Files.createDirectories(path.toAbsolutePath().getParent()); ImageIO.write(image, "png", path.toFile());
                } catch (Exception ex) { throw new RuntimeException(ex); }
                finally { if (panel != null) panel.stop(); }
            });
        }
    }
    private static void layout(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) if (child instanceof Container nested) layout(nested);
    }
}
