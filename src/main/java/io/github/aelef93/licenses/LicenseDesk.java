package io.github.aelef93.licenses;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Desktop view. SQL is isolated in the repository; dates are calculated using an injectable clock. */
public final class LicenseDesk extends JPanel {
    private static final Color INK = new Color(42, 61, 81), MUTED = new Color(113, 130, 148);
    private static final Color BLUE = new Color(69, 117, 165), BACKGROUND = new Color(245, 247, 250);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM uuuu", Locale.ENGLISH);
    private final LicenseRepository repo;
    private final Clock clock;
    private final DefaultTableModel model = new DefaultTableModel(
        new Object[]{"CLIENT", "AFM", "PHONE", "LICENSE", "EXPIRES", "DAYS LEFT", "STATUS"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JTextField search = new JTextField();
    private final JComboBox<String> filter = new JComboBox<>(new String[]{"All licenses", "Needs attention", "Due in 0–30 days", "Due in 31–60 days", "Expired", "Active"});
    private final JLabel total = metric(), soon = metric(), upcoming = metric(), expired = metric();
    private final JLabel banner = new JLabel(), count = new JLabel(), heading = new JLabel("Client overview");
    private final JButton edit = button("Edit client", false), renew = button("Renew license", true), delete = button("Delete", false);
    private List<ClientLicense> all = List.of();
    private final List<ClientLicense> visible = new ArrayList<>();
    private final Timer timer;

    public LicenseDesk(LicenseRepository repo, Clock clock, boolean demo) throws SQLException {
        this.repo = repo; this.clock = clock;
        setLayout(new BorderLayout()); setBackground(BACKGROUND);
        add(sidebar(demo), BorderLayout.WEST);
        JPanel body = new JPanel(new BorderLayout(0, 24)); body.setOpaque(false); body.setBorder(new EmptyBorder(30, 30, 24, 30));
        JPanel top = new JPanel(); top.setOpaque(false); top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel eyebrow = label("WORKSPACE  /  CLIENTS & LICENSES", 11, MUTED); eyebrow.setAlignmentX(LEFT_ALIGNMENT); top.add(eyebrow);
        top.add(Box.createVerticalStrut(12));
        JPanel titleRow = new JPanel(new BorderLayout()); titleRow.setOpaque(false); titleRow.setAlignmentX(LEFT_ALIGNMENT);
        heading.setFont(new Font("SansSerif", Font.BOLD, 28)); heading.setForeground(INK); titleRow.add(heading, BorderLayout.WEST);
        JButton add = button("+  New client", true); add.addActionListener(e -> editor(null, false)); titleRow.add(add, BorderLayout.EAST); top.add(titleRow);
        top.add(Box.createVerticalStrut(8));
        JLabel subtitle = label("A clear view of your clients. Every renewal, on time.", 13, MUTED); subtitle.setAlignmentX(LEFT_ALIGNMENT); top.add(subtitle);
        top.add(Box.createVerticalStrut(26));
        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0)); cards.setOpaque(false); cards.setAlignmentX(LEFT_ALIGNMENT);
        cards.add(card("Total clients", total, "Your current client records", new Color(232, 239, 247)));
        cards.add(card("Due within 30 days", soon, "Including licenses due today", new Color(225, 237, 249)));
        cards.add(card("Due in 31–60 days", upcoming, "Plan the next renewals", new Color(235, 240, 246)));
        cards.add(card("Expired", expired, "Follow up with these clients", new Color(245, 235, 232)));
        top.add(cards); top.add(Box.createVerticalStrut(18));
        JPanel notice = new JPanel(new BorderLayout(12, 0)); notice.setBackground(new Color(229, 239, 249)); notice.setBorder(new EmptyBorder(14, 16, 14, 16)); notice.setAlignmentX(LEFT_ALIGNMENT);
        banner.setForeground(INK); notice.add(banner, BorderLayout.CENTER);
        JButton review = button("View renewals  →", false); review.addActionListener(e -> filter.setSelectedIndex(1)); notice.add(review, BorderLayout.EAST); top.add(notice);
        body.add(top, BorderLayout.NORTH);
        JPanel records = new JPanel(new BorderLayout(0, 14)); records.setBackground(Color.WHITE); records.setBorder(new EmptyBorder(18, 18, 14, 18));
        JPanel tools = new JPanel(new BorderLayout(14, 0)); tools.setOpaque(false);
        search.putClientProperty("JTextField.placeholderText", "Search name, AFM, phone or license…"); search.setPreferredSize(new Dimension(300, 38));
        search.getAccessibleContext().setAccessibleName("Search clients"); filter.getAccessibleContext().setAccessibleName("Filter by license status");
        tools.add(search, BorderLayout.CENTER); tools.add(filter, BorderLayout.EAST); records.add(tools, BorderLayout.NORTH);
        table.setRowHeight(46); table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0)); table.setFillsViewportHeight(true); table.setForeground(INK);
        table.getTableHeader().setReorderingAllowed(false); table.getTableHeader().setPreferredSize(new Dimension(0, 40));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 10)); table.getTableHeader().setForeground(MUTED);
        table.setDefaultRenderer(Object.class, new CellRenderer());
        int[] widths = {160, 100, 140, 140, 115, 85, 150};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.getSelectionModel().addListSelectionListener(e -> updateActions());
        table.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { if (e.getClickCount() == 2 && selected() != null) editor(selected(), false); } });
        JScrollPane scroll = new JScrollPane(table); scroll.setColumnHeaderView(table.getTableHeader()); scroll.setBorder(BorderFactory.createEmptyBorder()); records.add(scroll, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout()); bottom.setOpaque(false); count.setForeground(MUTED); bottom.add(count, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false);
        edit.addActionListener(e -> editor(selected(), false)); renew.addActionListener(e -> editor(selected(), true)); delete.addActionListener(e -> deleteSelected());
        actions.add(delete); actions.add(edit); actions.add(renew); bottom.add(actions, BorderLayout.EAST); records.add(bottom, BorderLayout.SOUTH);
        body.add(records, BorderLayout.CENTER);
        JLabel footer = label(demo ? "DEMO WORKSPACE   •   Fictional data · changes disappear when you close the app" : "LOCAL WORKSPACE   •   Saved on this computer · notifications refresh every minute", 11, MUTED);
        body.add(footer, BorderLayout.SOUTH); add(body, BorderLayout.CENTER);
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });
        filter.addActionListener(e -> { heading.setText(filter.getSelectedIndex() == 0 ? "Client overview" : "License renewals"); applyFilter(); });
        reload();
        timer = new Timer(60_000, e -> refreshSummary()); timer.start();
    }

    private JPanel sidebar(boolean demo) {
        JPanel panel = new JPanel(new BorderLayout()); panel.setPreferredSize(new Dimension(190, 0)); panel.setBackground(new Color(232, 239, 246)); panel.setBorder(new EmptyBorder(34, 20, 25, 20));
        JPanel menu = new JPanel(); menu.setOpaque(false); menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        JLabel logo = label("◈  License Desk", 19, INK); menu.add(logo); menu.add(Box.createVerticalStrut(8)); menu.add(label("CLIENT MANAGEMENT", 10, MUTED)); menu.add(Box.createVerticalStrut(45));
        JButton clients = button("All clients", false); clients.setMaximumSize(new Dimension(160, 42)); clients.addActionListener(e -> { search.setText(""); filter.setSelectedIndex(0); }); menu.add(clients); menu.add(Box.createVerticalStrut(10));
        JButton renewals = button("Renewals", false); renewals.setMaximumSize(new Dimension(160, 42)); renewals.addActionListener(e -> { search.setText(""); filter.setSelectedIndex(1); }); menu.add(renewals);
        menu.add(Box.createVerticalStrut(28)); menu.add(label("SIMPLE. ORGANIZED.", 10, MUTED)); menu.add(Box.createVerticalStrut(5)); menu.add(label("Always a step ahead.", 11, MUTED));
        panel.add(menu, BorderLayout.NORTH);
        JPanel note = new JPanel(new GridLayout(0, 1, 0, 6)); note.setOpaque(false); note.add(label(demo ? "●  Demo mode" : "●  Local database", 12, BLUE)); note.add(label("License Desk / 1.0", 10, MUTED)); panel.add(note, BorderLayout.SOUTH); return panel;
    }
    private JPanel card(String title, JLabel value, String hint, Color color) {
        JPanel p = new JPanel(new BorderLayout(0, 8)); p.setBackground(color); p.setBorder(new EmptyBorder(16, 16, 16, 12));
        p.add(label(title, 12, INK), BorderLayout.NORTH); p.add(value, BorderLayout.CENTER); p.add(label(hint, 10, MUTED), BorderLayout.SOUTH); return p;
    }
    private static JLabel label(String text, int size, Color color) { JLabel l = new JLabel(text); l.setFont(new Font("SansSerif", Font.PLAIN, size)); l.setForeground(color); return l; }
    private static JLabel metric() { JLabel l = label("0", 32, INK); l.setFont(l.getFont().deriveFont(Font.BOLD)); return l; }
    private static JButton button(String text, boolean primary) {
        JButton b = new JButton(text); b.setFocusPainted(true); b.setMargin(new Insets(10, 14, 10, 14));
        b.setBackground(primary ? BLUE : Color.WHITE); b.setForeground(primary ? Color.WHITE : INK); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); return b;
    }
    private LocalDate today() { return LocalDate.now(clock); }
    private void reload() throws SQLException { all = repo.findAll(); refreshSummary(); }
    private void refreshSummary() {
        total.setText(String.valueOf(all.size())); soon.setText(String.valueOf(number(RenewalStatus.DUE_SOON)));
        upcoming.setText(String.valueOf(number(RenewalStatus.UPCOMING))); expired.setText(String.valueOf(number(RenewalStatus.EXPIRED)));
        long attention = all.size() - number(RenewalStatus.ACTIVE);
        banner.setText(attention == 0 ? "You're up to date. No renewals need attention." : attention + " license" + (attention == 1 ? " needs" : "s need") + " attention · Review upcoming and overdue renewals.");
        applyFilter();
    }
    private long number(RenewalStatus s) { return all.stream().filter(c -> RenewalStatus.of(c.expiresOn(), today()) == s).count(); }
    private void applyFilter() {
        ClientLicense previous = selected();
        String q = search.getText().strip().toLowerCase(Locale.ROOT); int selection = filter.getSelectedIndex();
        visible.clear(); model.setRowCount(0);
        for (ClientLicense c : all) {
            RenewalStatus status = RenewalStatus.of(c.expiresOn(), today());
            boolean matches = switch (selection) {
                case 1 -> status != RenewalStatus.ACTIVE;
                case 2 -> status == RenewalStatus.DUE_SOON;
                case 3 -> status == RenewalStatus.UPCOMING;
                case 4 -> status == RenewalStatus.EXPIRED;
                case 5 -> status == RenewalStatus.ACTIVE;
                default -> true;
            };
            String haystack = (c.fullName() + " " + c.afm() + " " + c.phone() + " " + c.licenseNumber()).toLowerCase(Locale.ROOT);
            if (!matches || !haystack.contains(q)) continue;
            visible.add(c); long days = ChronoUnit.DAYS.between(today(), c.expiresOn());
            model.addRow(new Object[]{c.fullName(), c.afm(), c.phone(), c.licenseNumber(), DATE.format(c.expiresOn()), days == 0 ? "Today" : days < 0 ? Math.abs(days) + " overdue" : days + " days", status});
        }
        count.setText(visible.isEmpty() ? (all.isEmpty() ? "No clients yet. Add your first client." : "No matching clients.") : visible.size() + " of " + all.size() + " clients");
        if (previous != null) for (int i = 0; i < visible.size(); i++) if (visible.get(i).id() == previous.id()) table.setRowSelectionInterval(i, i);
        updateActions();
    }
    private ClientLicense selected() { int row = table.getSelectedRow(); return row < 0 || row >= visible.size() ? null : visible.get(row); }
    private void updateActions() { boolean active = selected() != null; edit.setEnabled(active); renew.setEnabled(active); delete.setEnabled(active); }
    private void deleteSelected() {
        ClientLicense c = selected(); if (c == null) return;
        if (JOptionPane.showConfirmDialog(this, "Delete " + c.fullName() + " and their license? This cannot be undone.", "Delete client", JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.OK_OPTION) return;
        try { repo.delete(c.id()); reload(); } catch (SQLException ex) { showDatabaseError(ex); }
    }
    private void editor(ClientLicense c, boolean renewal) {
        if (renewal && c == null) return;
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), renewal ? "Renew license" : c == null ? "New client" : "Edit client", Dialog.ModalityType.APPLICATION_MODAL);
        JPanel form = new JPanel(new GridBagLayout()); form.setBorder(new EmptyBorder(24, 28, 24, 28)); form.setBackground(BACKGROUND);
        String[] labels = {"First name", "Last name", "AFM (9 digits)", "Phone", "License number", "Issue date (YYYY-MM-DD)", "Expiry date (YYYY-MM-DD)"};
        String[] values = c == null ? new String[]{"", "", "", "", "", today().toString(), today().plusYears(1).toString()}
            : new String[]{c.firstName(), c.lastName(), c.afm(), c.phone(), c.licenseNumber(), c.issuedOn().toString(), c.expiresOn().toString()};
        JTextField[] fields = new JTextField[labels.length];
        GridBagConstraints g = new GridBagConstraints(); g.gridx = 0; g.gridy = 0; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(0, 0, 14, 0);
        form.add(label(renewal ? "Update the dates below to record the renewal." : "Client details and their current license.", 13, MUTED), g);
        for (int i = 0; i < labels.length; i++) {
            g.gridy++; g.insets = new Insets(0, 0, 5, 0); JLabel caption = label(labels[i], 12, INK); form.add(caption, g);
            fields[i] = new JTextField(values[i], 30); caption.setLabelFor(fields[i]); fields[i].setPreferredSize(new Dimension(360, 36));
            if (renewal && i < 4) fields[i].setEditable(false);
            g.gridy++; g.insets = new Insets(0, 0, 12, 0); form.add(fields[i], g);
        }
        JLabel error = label(" ", 12, new Color(155, 73, 63)); g.gridy++; form.add(error, g);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false);
        JButton cancel = button("Cancel", false); cancel.addActionListener(e -> dialog.dispose()); actions.add(cancel);
        JButton save = button(renewal ? "Save renewal" : "Save client", true); actions.add(save);
        save.addActionListener(e -> {
            try {
                ClientLicense updated = new ClientLicense(c == null ? 0 : c.id(), fields[0].getText(), fields[1].getText(), fields[2].getText(), fields[3].getText(), fields[4].getText(), LocalDate.parse(fields[5].getText().strip()), LocalDate.parse(fields[6].getText().strip()));
                if (renewal && !updated.expiresOn().isAfter(c.expiresOn())) throw new IllegalArgumentException("Renewal must extend the previous expiry date.");
                if (renewal && !updated.expiresOn().isAfter(today())) throw new IllegalArgumentException("Renewed license must expire after today.");
                repo.save(updated); dialog.dispose(); reload();
            } catch (DateTimeParseException ex) { error.setText("Use valid dates in YYYY-MM-DD format."); }
            catch (IllegalArgumentException ex) { error.setText(ex.getMessage()); }
            catch (SQLException ex) { error.setText(databaseMessage(ex)); }
        });
        g.gridy++; g.insets = new Insets(4, 0, 0, 0); form.add(actions, g);
        dialog.setContentPane(form); dialog.getRootPane().setDefaultButton(save);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack(); dialog.setResizable(false); dialog.setLocationRelativeTo(this); dialog.setVisible(true);
    }
    private static String databaseMessage(SQLException ex) {
        if ("23505".equals(ex.getSQLState())) return "That AFM or license number already exists.";
        return "Database operation failed. Check the local data folder and try again.";
    }
    private void showDatabaseError(SQLException ex) { JOptionPane.showMessageDialog(this, databaseMessage(ex), "Database error", JOptionPane.ERROR_MESSAGE); }
    public void stop() { timer.stop(); }
    private static final class CellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            setBorder(new EmptyBorder(0, 8, 0, 8));
            setBackground(selected ? new Color(222, 236, 249) : row % 2 == 0 ? Color.WHITE : new Color(249, 251, 253));
            setForeground(INK); setFont(table.getFont().deriveFont(column == 0 ? Font.BOLD : Font.PLAIN, column == 6 ? 11f : 12f));
            // User-entered strings must be rendered literally, never interpreted as Swing HTML.
            putClientProperty("html", null);
            if (value instanceof RenewalStatus status) setForeground(switch (status) {
                case EXPIRED -> new Color(162, 77, 65);
                case DUE_SOON -> new Color(150, 107, 40);
                case UPCOMING -> BLUE;
                case ACTIVE -> new Color(69, 123, 108);
            });
            return this;
        }
    }
}
