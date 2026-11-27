package io.github.aelef93.licenses;

import java.sql.SQLException;
import java.time.LocalDate;

final class DemoData {
    private DemoData() {}
    static void seed(LicenseRepository repo, LocalDate today) throws SQLException {
        String[][] people = {{"Anna", "Demo", "000000001", "LIC-2026-001"}, {"Nikos", "Sample", "000000002", "LIC-2026-002"},
            {"Maria", "Example", "000000003", "LIC-2026-003"}, {"George", "Demo", "000000004", "LIC-2026-004"},
            {"Eleni", "Sample", "000000005", "LIC-2026-005"}, {"Alex", "Example", "000000006", "LIC-2026-006"}};
        int[] days = {-8, 0, 18, 42, 60, 180};
        for (int i = 0; i < people.length; i++) {
            String[] p = people[i];
            repo.save(new ClientLicense(0, p[0], p[1], p[2], "+30 210 000 0000", p[3], today.minusYears(1), today.plusDays(days[i])));
        }
    }
}
