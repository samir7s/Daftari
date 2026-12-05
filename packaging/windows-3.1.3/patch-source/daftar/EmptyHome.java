package daftar;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Main-window empty state; no notebook is created until the user chooses to. */
final class EmptyHome extends JFrame {
    private final Notebooks notebooks;
    private final PinStore pin;
    private final SingleInstance instance;
    private boolean handedOff;

    static void showHome(Notebooks notebooks, PinStore pin, SingleInstance instance) {
        new EmptyHome(notebooks, pin, instance).setVisible(true);
    }

    private EmptyHome(Notebooks notebooks, PinStore pin, SingleInstance instance) {
        super("دفتري");
        this.notebooks = notebooks;
        this.pin = pin;
        this.instance = instance;
        AppIcon.apply(this);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(960, 640));
        setSize(1180, 760);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                if (!handedOff) {
                    try { instance.close(); } catch (Exception ex) { ex.printStackTrace(); }
                    System.exit(0);
                }
            }
        });
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(App.BG);
        setContentPane(root);
        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(App.NAVY);
        side.setPreferredSize(new Dimension(218, 0));
        side.setBorder(new EmptyBorder(24, 14, 18, 14));
        side.add(center("دفتري", 36, true, App.WHITE));
        side.add(center("D A F T A R I", 12, true, new Color(158,205,201)));
        side.add(Box.createVerticalStrut(28));
        JButton home = App.button("الصفحة الرئيسية", App.TEAL, App.WHITE);
        home.setAlignmentX(Component.CENTER_ALIGNMENT);
        home.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        side.add(home);
        side.add(Box.createVerticalStrut(12));
        JButton sideCreate = App.button("+ إنشاء دفتر", App.NAVY, App.WHITE);
        sideCreate.setAlignmentX(Component.CENTER_ALIGNMENT);
        sideCreate.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        sideCreate.addActionListener(e -> createBook());
        side.add(sideCreate);
        side.add(Box.createVerticalGlue());
        side.add(center("إدارة ديون الزبائن", 13, false, App.WHITE));
        root.add(side, BorderLayout.EAST);

        JPanel main = new JPanel(new BorderLayout(0, 20));
        main.setBackground(App.BG);
        main.setBorder(new EmptyBorder(22, 24, 20, 24));
        JLabel heading = App.label("الصفحة الرئيسية", 26, true, App.INK);
        heading.setHorizontalAlignment(SwingConstants.RIGHT);
        main.add(heading, BorderLayout.NORTH);
        JPanel card = App.card(new GridBagLayout());
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setBorder(new EmptyBorder(24, 24, 24, 24));
        stack.add(center("أهلاً بك في دفتري", 30, true, App.INK));
        stack.add(Box.createVerticalStrut(16));
        stack.add(center("لا توجد دفاتر حتى الآن", 20, true, App.INK));
        stack.add(Box.createVerticalStrut(8));
        stack.add(center("أنشئ دفترك الأول لبدء تسجيل ديون الزبائن وتسديداتهم.", 16, false, App.MUTED));
        stack.add(Box.createVerticalStrut(28));
        JButton create = App.button("+ إنشاء دفتر", App.TEAL, App.WHITE);
        create.setAlignmentX(Component.CENTER_ALIGNMENT);
        create.setPreferredSize(new Dimension(220, 48));
        create.setMaximumSize(new Dimension(220, 48));
        create.addActionListener(e -> createBook());
        stack.add(create);
        card.add(stack);
        main.add(card, BorderLayout.CENTER);
        root.add(main, BorderLayout.CENTER);
        root.applyComponentOrientation(App.RTL);
        getRootPane().setDefaultButton(create);
    }

    private static JLabel center(String text, int size, boolean bold, Color color) {
        JLabel label = App.label(text, size, bold, color);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        return label;
    }

    private void createBook() {
        String name = App.askBookName(this, "إنشاء دفتر", "");
        if (name == null) return;
        Ledger ledger = null;
        try {
            // If the notebook was created before an error opening the UI, reuse it.
            var existing = notebooks.list(null, null);
            Notebooks.Book book = existing.isEmpty() ? notebooks.create(name) : existing.get(0);
            ledger = notebooks.open(book.id());
            App app = new App(ledger, notebooks, book.id(), pin, false);
            app.addWindowListener(new WindowAdapter() {
                @Override public void windowClosed(WindowEvent e) {
                    try { app.ledger.close(); } catch (Exception ex) { ex.printStackTrace(); }
                    try { instance.close(); } catch (Exception ex) { ex.printStackTrace(); }
                    System.exit(0);
                }
            });
            app.setBounds(getBounds());
            app.setExtendedState(getExtendedState());
            app.setVisible(true);
            handedOff = true;
            dispose();
        } catch (Exception ex) {
            if (ledger != null) try { ledger.close(); } catch (Exception close) { ex.addSuppressed(close); }
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "تعذر فتح الدفتر: " + ex.getMessage(), "دفتري", JOptionPane.ERROR_MESSAGE);
        }
    }
}
