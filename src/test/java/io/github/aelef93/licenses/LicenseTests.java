package io.github.aelef93.licenses;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class LicenseTests {
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 27);
    private LicenseRepository memory() throws SQLException { return new LicenseRepository("jdbc:h2:mem:" + UUID.randomUUID()); }
    private ClientLicense client(String afm, String license) {
        return new ClientLicense(0, "Anna", "Example", afm, "+30 210 000 0000", license, TODAY.minusYears(1), TODAY.plusDays(10));
    }
    @ParameterizedTest @CsvSource({"-1,EXPIRED", "0,DUE_SOON", "1,DUE_SOON", "30,DUE_SOON", "31,UPCOMING", "60,UPCOMING", "61,ACTIVE"})
    void exactRenewalBoundaries(int days, RenewalStatus expected) {
        assertEquals(expected, RenewalStatus.of(TODAY.plusDays(days), TODAY));
    }
    @Test void datesWorkAcrossLeapDayAndYearBoundary() {
        assertEquals(RenewalStatus.DUE_SOON, RenewalStatus.of(LocalDate.of(2028, 3, 1), LocalDate.of(2028, 1, 31)));
        assertEquals(RenewalStatus.UPCOMING, RenewalStatus.of(LocalDate.of(2027, 1, 30), LocalDate.of(2026, 12, 1)));
    }
    @Test void createEditRenewDelete() throws Exception {
        try (var repo = memory()) {
            repo.save(client("000000001", "LIC-1"));
            var saved = repo.findAll().getFirst(); assertTrue(saved.id() > 0); assertEquals("000000001", saved.afm());
            repo.save(new ClientLicense(saved.id(), "Ann", saved.lastName(), saved.afm(), saved.phone(), "LIC-2", TODAY, TODAY.plusYears(1)));
            var renewed = repo.findAll().getFirst(); assertEquals("Ann", renewed.firstName()); assertEquals("LIC-2", renewed.licenseNumber());
            assertEquals(RenewalStatus.ACTIVE, RenewalStatus.of(renewed.expiresOn(), TODAY));
            repo.delete(saved.id()); assertTrue(repo.findAll().isEmpty());
            // Deletion also releases unique license numbers through the foreign-key cascade.
            repo.save(client("000000002", "LIC-2")); assertEquals(1, repo.findAll().size());
        }
    }
    @Test void duplicateLicenseRollsBackClientInsert() throws Exception {
        try (var repo = memory()) {
            repo.save(client("000000001", "LIC-1"));
            assertThrows(SQLException.class, () -> repo.save(client("000000002", "LIC-1")));
            repo.save(client("000000002", "LIC-2")); // proves no orphan client was committed
            assertEquals(2, repo.findAll().size());
            assertThrows(SQLException.class, () -> repo.save(client("000000001", "LIC-3")));
        }
    }
    @Test void duplicateLicenseRollsBackClientEdit() throws Exception {
        try (var repo = memory()) {
            repo.save(client("000000001", "LIC-1")); repo.save(client("000000002", "LIC-2"));
            var first = repo.findAll().getFirst();
            assertThrows(SQLException.class, () -> repo.save(new ClientLicense(first.id(), "Changed", first.lastName(), first.afm(), first.phone(), "LIC-2", first.issuedOn(), first.expiresOn())));
            assertEquals("Anna", repo.findAll().getFirst().firstName());
        }
    }
    @Test void fileDatabasePersistsAfterReopen(@TempDir Path dir) throws Exception {
        String url = "jdbc:h2:file:" + dir.resolve("test");
        try (var repo = new LicenseRepository(url)) { repo.save(client("000000001", "LIC-1")); }
        try (var repo = new LicenseRepository(url)) { assertEquals("LIC-1", repo.findAll().getFirst().licenseNumber()); }
    }
    @Test void invalidRecordsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> client("123", "LIC-1"));
        assertThrows(IllegalArgumentException.class, () -> client("abcdefghi", "LIC-1"));
        assertThrows(IllegalArgumentException.class, () -> client("000000001", "  "));
        assertThrows(IllegalArgumentException.class, () -> new ClientLicense(0, " ", "Name", "000000001", "1234567", "LIC", TODAY, TODAY.plusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> new ClientLicense(0, "A", "Name", "000000001", "-------", "LIC", TODAY, TODAY.plusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> new ClientLicense(0, "A", "Name", "000000001", "1234567", "LIC", TODAY, TODAY));
    }
    @Test void namesAreStoredLiterally() throws Exception {
        try (var repo = memory()) {
            repo.save(new ClientLicense(0, "O'Brien", "Δοκιμή", "000000001", "1234567", "LIC'; DROP TABLE clients;--", TODAY, TODAY.plusYears(1)));
            assertEquals("O'Brien Δοκιμή", repo.findAll().getFirst().fullName());
        }
    }
}
