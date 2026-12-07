package frontend.sales.ui;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.*;

/** Professional data table: hover row, status badges, action links, empty state and optional pagination. */
public class DataTable extends JPanel {
    public enum Col { TEXT, MONEY, NUM, BADGE, ACTION }

    private final JTable table;
    private final DefaultTableModel model;
    private final Col[] cols;
    private final CardLayout cards = new CardLayout();
    private final JPanel stack = new JPanel(cards);
    private final JLabel emptyLabel = new JLabel("", SwingConstants.CENTER);
    private final JPanel footer = new JPanel(new BorderLayout());
    private final JLabel pageInfo = Ui.label("", Theme.plain(12), Theme.TEXT2);
    private final AppButton prev = new AppButton("Previous", null, AppButton.Kind.SECONDARY).small();
    private final AppButton next = new AppButton("Next", null, AppButton.Kind.SECONDARY).small();
    private List<Object[]> rows = new ArrayList<>();
    private List<Object> keys = new ArrayList<>();
    private int pageSize, page, hoverRow = -1, autoRows;
    private BiConsumer<Object, Integer> handler;
    private boolean rowClickable;

    public DataTable(String[] names, Col[] cols, String emptyText) {
        super(new BorderLayout());
        this.cols = cols;
        setOpaque(false);
        model = new DefaultTableModel(names, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(Theme.ROW_H);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setFocusable(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setBackground(Color.WHITE);
        table.setDefaultRenderer(Object.class, new CellRenderer());
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setResizingAllowed(true);
        header.setDefaultRenderer(new HeaderRenderer());
        header.setPreferredSize(new Dimension(100, 42));

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(null);
        sp.getViewport().setBackground(Color.WHITE);
        sp.getVerticalScrollBar().setUnitIncrement(Theme.ROW_H);

        emptyLabel.setText("<html><div style='text-align:center'>" + emptyText + "</div></html>");
        emptyLabel.setFont(Theme.plain(14));
        emptyLabel.setForeground(Theme.TEXT2);
        emptyLabel.setIcon(Icons.of(Icons.Type.BOX, 40, new Color(0xC3CDD4)));
        emptyLabel.setVerticalTextPosition(SwingConstants.BOTTOM);
        emptyLabel.setHorizontalTextPosition(SwingConstants.CENTER);
        emptyLabel.setIconTextGap(12);
        JPanel emptyWrap = new JPanel(new BorderLayout());
        emptyWrap.setBackground(Color.WHITE);
        emptyWrap.add(emptyLabel);

        stack.add(sp, "table");
        stack.add(emptyWrap, "empty");

        Card card = new Card(new BorderLayout(), 0);
        card.setBorder(new EmptyBorder(1, 1, 4, 1));
        JPanel inner = new JPanel(new BorderLayout());
        inner.setOpaque(false);
        inner.add(stack, BorderLayout.CENTER);
        footer.setBackground(Color.WHITE);
        footer.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Theme.BORDER), new EmptyBorder(8, 14, 8, 14)));
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        nav.setOpaque(false);
        nav.add(prev);
        nav.add(next);
        footer.add(pageInfo, BorderLayout.WEST);
        footer.add(nav, BorderLayout.EAST);
        footer.setVisible(false);
        inner.add(footer, BorderLayout.SOUTH);
        card.add(inner, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        prev.addActionListener(e -> { if (page > 0) { page--; refresh(); } });
        next.addActionListener(e -> { if ((page + 1) * pageSize < rows.size()) { page++; refresh(); } });

        table.addMouseMotionListener(new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int r = table.rowAtPoint(e.getPoint()), c = table.columnAtPoint(e.getPoint());
                if (r != hoverRow) { hoverRow = r; table.repaint(); }
                boolean link = r >= 0 && c >= 0 && (isAction(c) || rowClickable);
                table.setCursor(Cursor.getPredefinedCursor(link ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseExited(MouseEvent e) { hoverRow = -1; table.repaint(); }
            @Override public void mouseClicked(MouseEvent e) {
                int r = table.rowAtPoint(e.getPoint()), c = table.columnAtPoint(e.getPoint());
                if (r < 0 || c < 0 || handler == null) return;
                if (isAction(c) || rowClickable) handler.accept(keyAt(r), c);
            }
        });
        refresh();
    }

    private boolean isAction(int c) { return c < cols.length && cols[c] == Col.ACTION; }

    /** Handler receives the row key and the clicked column index. Row clicks also trigger it when rowClickable. */
    public void onClick(boolean rowClickable, BiConsumer<Object, Integer> h) { this.rowClickable = rowClickable; this.handler = h; }
    public void setPageSize(int n) { pageSize = n; }
    public void setAutoHeight(int maxRows) { autoRows = maxRows; }
    public JTable getTable() { return table; }

    public void setColumnWidths(int... w) {
        for (int i = 0; i < w.length && i < table.getColumnCount(); i++) table.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
    }

    public void setRows(List<Object[]> r, List<?> k) {
        rows = new ArrayList<>(r);
        keys = new ArrayList<>(k);
        page = 0;
        refresh();
    }

    public Object getSelectedKey() {
        int r = table.getSelectedRow();
        return r < 0 ? null : keyAt(r);
    }

    private Object keyAt(int viewRow) {
        int i = (pageSize > 0 ? page * pageSize : 0) + viewRow;
        return i >= 0 && i < keys.size() ? keys.get(i) : null;
    }

    private void refresh() {
        model.setRowCount(0);
        int from = pageSize > 0 ? page * pageSize : 0;
        int to = pageSize > 0 ? Math.min(rows.size(), from + pageSize) : rows.size();
        for (int i = from; i < to; i++) model.addRow(rows.get(i));
        cards.show(stack, rows.isEmpty() ? "empty" : "table");
        boolean paged = pageSize > 0 && rows.size() > pageSize;
        footer.setVisible(paged);
        if (paged) {
            pageInfo.setText("Showing " + (from + 1) + "–" + to + " of " + rows.size());
            prev.setEnabled(page > 0);
            next.setEnabled(to < rows.size());
        }
        revalidate();
        repaint();
    }

    @Override public Dimension getPreferredSize() {
        if (autoRows <= 0) return super.getPreferredSize();
        int visible = rows.isEmpty() ? 2 : Math.min(autoRows, model.getRowCount());
        int h = 42 + Math.max(visible, 1) * Theme.ROW_H + 6 + (footer.isVisible() ? 48 : 0);
        return new Dimension(super.getPreferredSize().width, h);
    }

    @Override public Dimension getMaximumSize() {
        return autoRows > 0 ? new Dimension(Integer.MAX_VALUE, getPreferredSize().height) : super.getMaximumSize();
    }

    private class HeaderRenderer implements TableCellRenderer {
        private final JLabel l = new JLabel();
        HeaderRenderer() {
            l.setOpaque(true);
            l.setBackground(new Color(0xF8FAFB));
            l.setForeground(Theme.TEXT2);
            l.setFont(Theme.bold(12));
        }
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            l.setText(v == null ? "" : v.toString());
            boolean right = c < cols.length && cols[c] == Col.MONEY || c < cols.length && cols[c] == Col.NUM;
            l.setHorizontalAlignment(right ? SwingConstants.RIGHT : SwingConstants.LEFT);
            l.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(0, 12, 0, 12)));
            return l;
        }
    }

    private class CellRenderer implements TableCellRenderer {
        private final JLabel l = new JLabel();
        private final Badge badge = new Badge();
        CellRenderer() { l.setOpaque(true); }

        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
            Color bg = sel ? Theme.ROW_SELECTED : r == hoverRow ? Theme.ROW_HOVER : Color.WHITE;
            Col kind = c < cols.length ? cols[c] : Col.TEXT;
            String text = v == null ? "" : v.toString();
            CompoundBorder border = new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(0xEFF3F5)), new EmptyBorder(0, 12, 0, 12));
            if (kind == Col.BADGE) {
                badge.set(text, bg, border);
                return badge;
            }
            l.setText(text);
            l.setBackground(bg);
            l.setBorder(border);
            l.setFont(kind == Col.ACTION ? Theme.bold(13) : Theme.plain(13));
            l.setForeground(kind == Col.ACTION ? Theme.ACCENT : Theme.TEXT);
            l.setHorizontalAlignment(kind == Col.MONEY || kind == Col.NUM ? SwingConstants.RIGHT : SwingConstants.LEFT);
            return l;
        }
    }

    private static class Badge extends JPanel {
        private String text = "";
        void set(String t, Color bg, javax.swing.border.Border b) { text = t; setBackground(bg); setBorder(b); }
        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (text.isEmpty()) return;
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(Theme.bold(12));
            FontMetrics fm = g.getFontMetrics();
            int w = fm.stringWidth(text) + 24, h = 26, x = 12, y = (getHeight() - h) / 2;
            Color c = Theme.statusColor(text);
            g.setColor(Theme.alpha(c, 30));
            g.fillRoundRect(x, y, w, h, h, h);
            g.setColor(c);
            g.drawString(text, x + 12, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }
    }
}
