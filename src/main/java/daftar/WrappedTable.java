package daftar;

import java.awt.*;
import java.util.Objects;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;

/** Wraps full cell text, with variable row heights, including on printed statements. */
final class WrappedTable {
    private static final int MIN_ROW = 39;
    private static final ComponentOrientation RTL = ComponentOrientation.RIGHT_TO_LEFT;
    private WrappedTable() {}

    private static boolean hasDetails(JTable table) {
        for (int col = 0; col < table.getColumnCount(); col++) {
            String name = table.getColumnName(col);
            if (name.equals("الوصف") || name.equals("ملاحظات")) return true;
        }
        return false;
    }

    static JTable install(JTable table) {
        if (!hasDetails(table)) return table;
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        for (int col = 0; col < table.getColumnCount(); col++) {
            TableColumn c = table.getColumnModel().getColumn(col);
            int width = widthFor(table.getColumnName(col), false);
            c.setMinWidth(table.getColumnName(col).equals("الوصف") || table.getColumnName(col).equals("ملاحظات") ? 150 : 40);
            c.setPreferredWidth(width);
            c.setWidth(width);
        }
        table.setDefaultRenderer(Object.class, new WrapRenderer());
        final boolean[] pending = {false};
        Runnable schedule = () -> {
            if (pending[0]) return;
            pending[0] = true;
            SwingUtilities.invokeLater(() -> {
                pending[0] = false;
                fitRows(table);
            });
        };
        table.getModel().addTableModelListener(e -> schedule.run());
        table.getColumnModel().addColumnModelListener(new TableColumnModelListener() {
            public void columnAdded(TableColumnModelEvent e) { schedule.run(); }
            public void columnRemoved(TableColumnModelEvent e) { schedule.run(); }
            public void columnMoved(TableColumnModelEvent e) { schedule.run(); }
            public void columnMarginChanged(ChangeEvent e) { schedule.run(); }
            public void columnSelectionChanged(ListSelectionEvent e) {}
        });
        table.addPropertyChangeListener("font", e -> schedule.run());
        fitRows(table);
        return table;
    }

    private static int widthFor(String name, boolean print) {
        return switch (name) {
            case "الوصف", "ملاحظات" -> print ? 460 : 320;
            case "رقم" -> 50;
            case "التاريخ", "موعد التسديد" -> 112;
            case "الاسم", "الزبون" -> 170;
            case "الهاتف" -> 126;
            case "الحركة", "الحالة", "النوع" -> 92;
            case "الرصيد بعد الحركة", "الرصيد الحالي" -> 140;
            default -> 125;
        };
    }

    static void fitRows(JTable table) {
        if (!hasDetails(table)) return;
        for (int row = 0; row < table.getRowCount(); row++) {
            int height = MIN_ROW;
            for (int col = 0; col < table.getColumnCount(); col++) {
                Component renderer = table.prepareRenderer(table.getCellRenderer(row, col), row, col);
                int width = Math.max(1, table.getColumnModel().getColumn(col).getWidth() - table.getColumnModel().getColumnMargin());
                renderer.setSize(width, 32767);
                height = Math.max(height, renderer.getPreferredSize().height + table.getRowMargin() + 2);
            }
            if (table.getRowHeight(row) != height) table.setRowHeight(row, height);
        }
        table.revalidate();
        table.repaint();
    }

    /** Separate layout for paper; keeps user-selected screen widths out of printing. */
    static JTable printableCopy(JTable original) {
        if (!hasDetails(original)) return original;
        DefaultTableModel model = new DefaultTableModel();
        for (int c = 0; c < original.getColumnCount(); c++) model.addColumn(original.getColumnName(c));
        for (int r = 0; r < original.getRowCount(); r++) {
            Object[] row = new Object[original.getColumnCount()];
            for (int c = 0; c < row.length; c++) row[c] = original.getValueAt(r,c);
            model.addRow(row);
        }
        JTable copy = new JTable(model);
        copy.setComponentOrientation(RTL);
        copy.setFont(original.getFont());
        copy.setForeground(Color.BLACK);
        copy.setBackground(Color.WHITE);
        copy.setGridColor(new Color(215, 215, 215));
        copy.setShowGrid(true);
        copy.getTableHeader().setComponentOrientation(RTL);
        copy.getTableHeader().setFont(original.getTableHeader().getFont());
        copy.getTableHeader().setReorderingAllowed(false);
        copy.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        copy.setDefaultRenderer(Object.class, new WrapRenderer());
        int width = 0;
        for (int c = 0; c < copy.getColumnCount(); c++) {
            int w = widthFor(copy.getColumnName(c), true);
            TableColumn tc = copy.getColumnModel().getColumn(c);
            tc.setPreferredWidth(w); tc.setWidth(w);
            width += w;
        }
        fitRows(copy);
        int height = 0;
        for (int r = 0; r < copy.getRowCount(); r++) height += copy.getRowHeight(r);
        copy.setSize(width, height);
        copy.getTableHeader().setSize(width, Math.max(30, copy.getTableHeader().getPreferredSize().height));
        return copy;
    }

    private static final class WrapRenderer extends JTextArea implements TableCellRenderer {
        WrapRenderer() {
            setLineWrap(true);
            setWrapStyleWord(true);
            setEditable(false);
            setOpaque(true);
            setComponentOrientation(RTL);
            setBorder(new EmptyBorder(6, 7, 6, 7));
        }
        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focus, int row, int column) {
            setFont(table.getFont());
            setForeground(selected ? table.getSelectionForeground() : table.getForeground());
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            setText(Objects.toString(value, ""));
            return this;
        }
    }
}
