package io.github.aelef93.licenses;

import org.junit.jupiter.api.Test;
import javax.swing.*;
import java.awt.*;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class DesktopTests {
    @Test void searchAndRenewalFiltersUseTheStoredRecords() throws Exception {
        Main.configureTheme();
        try (var repo = new LicenseRepository("jdbc:h2:mem:" + UUID.randomUUID())) {
            Clock clock = Clock.fixed(Instant.parse("2026-11-27T12:00:00Z"), ZoneOffset.UTC);
            DemoData.seed(repo, LocalDate.now(clock));
            SwingUtilities.invokeAndWait(() -> {
                LicenseDesk desk = null;
                try {
                    desk = new LicenseDesk(repo, clock, true);
                    var components = descendants(desk);
                    JTable table = (JTable) components.stream().filter(c -> c instanceof JTable).findFirst().orElseThrow();
                    JTextField search = (JTextField) components.stream().filter(c -> c instanceof JTextField).findFirst().orElseThrow();
                    JComboBox<?> filter = (JComboBox<?>) components.stream().filter(c -> c instanceof JComboBox).findFirst().orElseThrow();
                    assertEquals(6, table.getRowCount());
                    filter.setSelectedIndex(1); assertEquals(5, table.getRowCount());
                    filter.setSelectedIndex(2); assertEquals(2, table.getRowCount());
                    filter.setSelectedIndex(3); assertEquals(2, table.getRowCount());
                    filter.setSelectedIndex(4); assertEquals(1, table.getRowCount());
                    filter.setSelectedIndex(0); search.setText("ANNA"); assertEquals(1, table.getRowCount());
                    search.setText("000000003"); assertEquals(1, table.getRowCount());
                    search.setText("no match"); assertEquals(0, table.getRowCount());
                } catch (Exception ex) { throw new RuntimeException(ex); }
                finally { if (desk != null) desk.stop(); }
            });
        }
    }
    private static List<Component> descendants(Container parent) {
        List<Component> out = new ArrayList<>();
        for (Component c : parent.getComponents()) { out.add(c); if (c instanceof Container child) out.addAll(descendants(child)); }
        return out;
    }
}
