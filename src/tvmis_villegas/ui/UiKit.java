package tvmis_villegas.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;

/**
 * Shared UI toolkit for all TVMIS panels. Restyled to match the official HTML
 * reference design (LTO Region XI — Traffic Violation Management Information
 * System) with professional government-system styling: elevated cards, clear
 * typographic hierarchy, status badges, and consistent spacing.
 *
 * <p>Color palette follows the LTO design system:</p>
 * <ul>
 *   <li>Sidebar bg: #0B1B2B — deep navy</li>
 *   <li>Section headers: #164E9A — professional blue</li>
 *   <li>LTO Blue #0038A8 — primary buttons / links</li>
 *   <li>LTO Red #CE1126 — danger / fine amounts</li>
 *   <li>Page background #F1F5F9 — light slate</li>
 *   <li>Card white #FFFFFF — clean surfaces</li>
 *   <li>Borders #E2E8F0 / #CBD5E1 — subtle dividers</li>
 * </ul>
 *
 * <p>Constraint: {@link login.java} and {@link SignUp.java} backgrounds are
 * intentionally left unchanged per user request.</p>
 */
public final class UiKit {

    private UiKit() {}

    // ============================================================
    // Palette — LTO Region XI government design system
    // ============================================================

    /** Sidebar / deep background: #0B1B2B */
    public static final Color SIDEBAR_BG   = new Color(11, 27, 43);
    /** Sidebar border / divider: #24384B */
    public static final Color SIDEBAR_LINE = new Color(36, 56, 75);
    /** Section header bg: #164E9A */
    public static final Color SECTION_BG   = new Color(22, 78, 154);
    /** Primary LTO blue: #0038A8 */
    public static final Color LTO_BLUE     = new Color(0, 56, 168);
    /** LTO blue hover: #002d87 */
    public static final Color LTO_BLUE_H   = new Color(0, 45, 135);
    /** LTO red: #CE1126 */
    public static final Color LTO_RED      = new Color(206, 17, 38);
    /** LTO gold: #FCD116 */
    public static final Color LTO_GOLD     = new Color(252, 209, 22);

    /** Page background: #F1F5F9 */
    public static final Color SLATE_100    = new Color(241, 245, 249);
    /** Table headers / muted surfaces: #F8FAFC */
    public static final Color SLATE_50     = new Color(248, 250, 252);
    /** Borders / dividers: #E2E8F0 */
    public static final Color SLATE_200    = new Color(226, 232, 240);
    /** Stronger border: #CBD5E1 */
    public static final Color SLATE_300    = new Color(203, 213, 225);
    /** Heading text: #1E293B */
    public static final Color SLATE_900    = new Color(30, 41, 59);
    /** Body text: #334155 */
    public static final Color SLATE_700    = new Color(51, 65, 85);
    /** Muted text: #64748B */
    public static final Color SLATE_500    = new Color(100, 116, 139);
    /** Placeholder / helper text: #94A3B8 */
    public static final Color SLATE_400    = new Color(148, 163, 184);
    /** White surface */
    public static final Color WHITE        = Color.WHITE;

    /** Success badge bg #D1FAE5 */
    public static final Color EMERALD_100  = new Color(209, 250, 229);
    /** Success badge text #047857 */
    public static final Color EMERALD_700  = new Color(4, 120, 87);
    /** Warning badge bg #FEF3C7 */
    public static final Color AMBER_100    = new Color(254, 243, 199);
    /** Warning badge text #B45309 */
    public static final Color AMBER_800    = new Color(180, 83, 9);
    /** Danger badge bg #FEE2E2 */
    public static final Color RED_100      = new Color(254, 226, 226);
    /** Danger badge text #B91C1C */
    public static final Color RED_800      = new Color(185, 28, 28);

    // Backward-compatible aliases for existing panel code (to be migrated)
    public static final Color NAVY       = SECTION_BG;
    public static final Color NAVY_DARK  = SIDEBAR_BG;
    public static final Color ROYAL      = LTO_BLUE;
    public static final Color ROYAL_HOVER = LTO_BLUE_H;
    public static final Color GRAY_BG    = SLATE_100;
    public static final Color GRAY_LINE  = SLATE_200;
    public static final Color OFF_PAPER  = WHITE;
    public static final Color MUTED      = SLATE_50;
    public static final Color TEXT_DARK  = SLATE_900;
    public static final Color TEXT_MUTED = SLATE_500;
    public static final Color GREEN      = EMERALD_700;
    public static final Color GREEN_TEXT = EMERALD_700;
    public static final Color RED        = LTO_RED;
    public static final Color AMBER      = LTO_GOLD;
    public static final Color GHOST_HOVER = SLATE_50;

    // Base font — bundled Lato (OFL, src/tvmis_villegas/ui/fonts/), falls
    // back to Segoe UI when the resource cannot be loaded or registered.
    private static final Font BASE = loadBaseFont();

    public static final Font FONT_BASE   = BASE.deriveFont(Font.PLAIN, 13f);

    private static Font loadBaseFont() {
        try (java.io.InputStream in =
                 UiKit.class.getResourceAsStream("/tvmis_villegas/ui/fonts/Lato-Regular.ttf")) {
            if (in != null) {
                Font regular = Font.createFont(Font.TRUETYPE_FONT, in);
                if (java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(regular)) {
                    try (java.io.InputStream boldIn =
                             UiKit.class.getResourceAsStream("/tvmis_villegas/ui/fonts/Lato-Bold.ttf")) {
                        if (boldIn != null) {
                            Font bold = Font.createFont(Font.TRUETYPE_FONT, boldIn);
                            java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(bold);
                        }
                    }
                    return new Font("Lato", Font.PLAIN, 13);
                }
            }
        } catch (Exception ignored) {
            // fall through to the system font
        }
        return new Font("Segoe UI", Font.PLAIN, 13);
    }

    // Typography — mapped from HTML Inter sizes
    public static final Font F_TITLE   = BASE.deriveFont(Font.BOLD, 20f);   // page title
    public static final Font F_PAGE_SUB  = BASE.deriveFont(Font.PLAIN, 13f); // page subtitle
    public static final Font F_SECTION = BASE.deriveFont(Font.BOLD, 11f);   // section header uppercase
    public static final Font F_LABEL   = BASE.deriveFont(Font.BOLD, 12f);   // form labels
    public static final Font F_FIELD   = BASE.deriveFont(Font.PLAIN, 13f);  // input text
    public static final Font F_BTN     = BASE.deriveFont(Font.BOLD, 12f);   // buttons
    public static final Font F_TABLE   = BASE.deriveFont(Font.PLAIN, 12f);  // table body
    public static final Font F_TABLE_H = BASE.deriveFont(Font.BOLD, 11f);   // table header
    public static final Font F_STAT    = BASE.deriveFont(Font.BOLD, 24f);   // KPI values
    public static final Font F_STAT_LABEL = BASE.deriveFont(Font.BOLD, 11f); // KPI labels
    public static final Font F_BADGE   = BASE.deriveFont(Font.BOLD, 10f);   // status badges
    public static final Font F_MONO    = new Font("Consolas", Font.PLAIN, 11);
    public static final Font F_MONO_B  = new Font("Consolas", Font.BOLD, 11);

    /** Lato at an arbitrary size for screens outside the kit (shell, login). */
    public static Font lato(int style, float size) {
        return BASE.deriveFont(style, size);
    }

    // Button metrics — HTML px-5 py-3 / px-3.5 py-2.5 rounded
    public static final int    BTN_HEIGHT = 38;
    public static final int    BTN_SMALL_HEIGHT = 32;
    public static final Insets BTN_INSETS = new Insets(10, 20, 10, 20);
    public static final Insets BTN_SMALL_INSETS = new Insets(6, 14, 6, 14);

    // ============================================================
    // Elevated cards — double border simulates subtle shadow
    // ============================================================
    public static JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(WHITE);
        p.setBorder(new MatteBorder(1, 1, 1, 1, SLATE_200));
        p.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(1, 1, 1, 1, new Color(226, 232, 240)),
            new EmptyBorder(18, 22, 18, 22)));
        return p;
    }

    /** Section card with a navy header bar and white body. */
    public static JPanel sectionPanel(String title) {
        return sectionPanel(title, null);
    }

    /** Section card with title, optional icon, and left accent line. */
    public static JPanel sectionPanel(String title, Icon icon) {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(1, 1, 1, 1, SLATE_200),
            new EmptyBorder(0, 0, 0, 0)));

        // Header bar with left accent
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(SECTION_BG);
        header.setBorder(new EmptyBorder(9, 18, 9, 18));
        if (icon != null) {
            JLabel ic = new JLabel(icon);
            ic.setForeground(new Color(174, 194, 216));
            header.add(ic, BorderLayout.WEST);
        }
        JLabel t = new JLabel(title);
        t.setFont(F_SECTION);
        t.setForeground(WHITE);
        header.add(t, BorderLayout.CENTER);

        // Left accent strip
        JPanel accent = new JPanel(new BorderLayout());
        accent.setBackground(LTO_BLUE);
        accent.setPreferredSize(new Dimension(3, 0));
        header.add(accent, BorderLayout.WEST);

        panel.add(header, BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(0, 0));
        body.setBackground(WHITE);
        body.setBorder(new EmptyBorder(18, 22, 18, 22));
        panel.add(body, BorderLayout.CENTER);
        return panel;
    }

    /** Returns the body panel of a sectionPanel so callers can add content. */
    public static JPanel sectionBodyOf(JPanel sectionPanel) {
        return (JPanel) sectionPanel.getComponent(1);
    }

    /** KPI stat card — clean white card with accent strip, label, value, hint. */
    public static JPanel statCard(String labelText, String value, Color accent, String hint) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(WHITE);
        card.setBorder(new MatteBorder(1, 1, 1, 1, SLATE_200));

        // Left accent strip
        JPanel strip = new JPanel();
        strip.setBackground(accent);
        strip.setPreferredSize(new Dimension(4, 0));

        JPanel top = new JPanel(new BorderLayout(0, 0));
        top.setBackground(WHITE);
        JLabel lab = new JLabel(labelText.toUpperCase());
        lab.setFont(F_STAT_LABEL);
        lab.setForeground(SLATE_500);
        top.add(lab, BorderLayout.WEST);

        JLabel val = new JLabel(value);
        val.setFont(F_STAT);
        val.setForeground(SLATE_900);
        val.setBorder(new EmptyBorder(2, 0, 0, 0));

        JLabel h = new JLabel(hint);
        h.setFont(F_LABEL.deriveFont(Font.PLAIN, 10f));
        h.setForeground(SLATE_500);
        h.setBorder(new EmptyBorder(2, 0, 0, 0));

        card.add(strip, BorderLayout.WEST);
        card.add(top, BorderLayout.NORTH);
        card.add(val, BorderLayout.CENTER);
        card.add(h, BorderLayout.SOUTH);
        return card;
    }

    /** KPI stat card that also returns its value label so callers can refresh it later. */
    public static Object[] statCardWithValue(String labelText, String value, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(WHITE);
        card.setBorder(new MatteBorder(1, 1, 1, 1, SLATE_200));

        JPanel strip = new JPanel();
        strip.setBackground(accent);
        strip.setPreferredSize(new Dimension(4, 0));

        JPanel top = new JPanel(new BorderLayout(0, 0));
        top.setBackground(WHITE);
        JLabel lab = new JLabel(labelText.toUpperCase());
        lab.setFont(F_STAT_LABEL);
        lab.setForeground(SLATE_500);
        top.add(lab, BorderLayout.WEST);

        JLabel val = new JLabel(value);
        val.setFont(F_STAT);
        val.setForeground(SLATE_900);
        val.setBorder(new EmptyBorder(2, 0, 0, 0));

        JLabel h = new JLabel("");
        h.setFont(F_LABEL.deriveFont(Font.PLAIN, 10f));
        h.setForeground(SLATE_500);
        h.setBorder(new EmptyBorder(2, 0, 0, 0));

        card.add(strip, BorderLayout.WEST);
        card.add(top, BorderLayout.NORTH);
        card.add(val, BorderLayout.CENTER);
        card.add(h, BorderLayout.SOUTH);
        return new Object[]{card, val};
    }

    /** Pill-shaped status badge — px-2.5 py-1 rounded-full text-[10px] font-bold */
    public static JLabel statusBadge(String text, Color bgColor, Color textColor) {
        JLabel chip = new JLabel(text);
        chip.setFont(F_BADGE);
        chip.setForeground(textColor);
        chip.setBackground(bgColor);
        chip.setOpaque(true);
        chip.setBorder(new EmptyBorder(3, 10, 3, 10));
        return chip;
    }

    /** Status badge preset for common government statuses. */
    public static JLabel statusBadge(String status) {
        String s = status == null ? "" : status.toUpperCase();
        switch (s) {
            case "PAID":        return statusBadge("PAID", EMERALD_100, EMERALD_700);
            case "UNPAID":      return statusBadge("UNPAID", AMBER_100, AMBER_800);
            case "PARTIAL":     return statusBadge("PARTIAL", RED_100, RED_800);
            case "ACTIVE":      return statusBadge("ACTIVE", EMERALD_100, EMERALD_700);
            case "INACTIVE":    return statusBadge("INACTIVE", SLATE_50, SLATE_500);
            case "ARCHIVED":    return statusBadge("ARCHIVED", SLATE_50, SLATE_500);
            case "PENDING":     return statusBadge("PENDING", AMBER_100, AMBER_800);
            case "APPROVED":    return statusBadge("APPROVED", EMERALD_100, EMERALD_700);
            case "REJECTED":    return statusBadge("REJECTED", RED_100, RED_800);
            default:            return statusBadge(s, SLATE_50, SLATE_500);
        }
    }

    // ============================================================
    // Form fields — label above input, consistent heights
    // ============================================================
    public static PlaceholderTextField field(String placeholder) {
        PlaceholderTextField f = new PlaceholderTextField(placeholder);
        f.setFont(F_FIELD);
        f.setPreferredSize(new Dimension(0, 36));
        f.setMinimumSize(new Dimension(100, 36));
        f.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(SLATE_200, 1),
            new EmptyBorder(8, 12, 8, 12)));
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(LTO_BLUE, 2),
                    new EmptyBorder(7, 11, 7, 11)));
            }
            @Override public void focusLost(FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(SLATE_200, 1),
                    new EmptyBorder(8, 12, 8, 12)));
            }
        });
        return f;
    }

    /** Read-only display field (HTML bg-slate-50 border border-slate-200). */
    public static PlaceholderTextField displayField(String value) {
        PlaceholderTextField f = new PlaceholderTextField(value);
        f.setFont(F_MONO);
        f.setEditable(false);
        f.setPreferredSize(new Dimension(0, 36));
        f.setMinimumSize(new Dimension(100, 36));
        f.setBackground(SLATE_50);
        f.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(SLATE_200, 1),
            new EmptyBorder(8, 12, 8, 12)));
        f.setForeground(SLATE_900);
        return f;
    }

    /** Sets consistent height on combo boxes and text areas.
     *  Combo boxes keep their natural preferred width (GridLayout-safe) while
     *  forcing a consistent 36px height. An already-set preferred width is
     *  preserved so callers can size a combo wider before calling this. */
    public static void setFieldHeight(Component c) {
        if (c instanceof javax.swing.JComboBox<?> cb) {
            Dimension d = cb.getPreferredSize();
            int keepWidth = Math.max(Math.max(cb.getWidth() > 0 ? cb.getWidth() : d.width, d.width), 120);
            cb.setPreferredSize(new Dimension(keepWidth, 36));
            cb.setMinimumSize(new Dimension(100, 36));
            cb.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            cb.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(SLATE_200, 1),
                new EmptyBorder(8, 12, 8, 12)));
        } else if (c instanceof javax.swing.JTextArea ta) {
            ta.setPreferredSize(new Dimension(0, 80));
            ta.setMinimumSize(new Dimension(100, 80));
            ta.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(SLATE_200, 1),
                new EmptyBorder(8, 12, 8, 12)));
        } else if (c instanceof javax.swing.JTextField tf) {
            tf.setPreferredSize(new Dimension(0, 36));
            tf.setMinimumSize(new Dimension(100, 36));
            tf.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(SLATE_200, 1),
                new EmptyBorder(8, 12, 8, 12)));
        }
    }

    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(F_LABEL);
        l.setForeground(SLATE_700);
        return l;
    }

    /** Label with required asterisk. */
    public static JLabel label(String text, boolean required) {
        JLabel l = new JLabel(text + (required ? " *" : ""));
        l.setFont(F_LABEL);
        l.setForeground(SLATE_700);
        return l;
    }

    public static JPanel labeled(String labelText, Component field) {
        return labeled(labelText, field, false);
    }

    public static JPanel labeled(String labelText, Component field, boolean required) {
        JPanel p = new JPanel(new BorderLayout(4, 4));
        p.setBackground(WHITE);
        JLabel l = label(labelText, required);
        p.add(l, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    /** Alias for labeled() — kept for compatibility with older panel code. */
    public static JPanel formGroup(String labelText, Component field) {
        return labeled(labelText, field);
    }

    // ============================================================
    // Buttons — government system variants
    // ============================================================
    public static JButton primaryButton(String text) {
        return primaryButton(text, null);
    }

    public static JButton primaryButton(String text, Icon icon) {
        JButton b = new JButton(text, icon);
        b.setBackground(LTO_BLUE);
        b.setForeground(WHITE);
        b.setFont(F_BTN);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setMargin(BTN_INSETS);
        b.setPreferredSize(new Dimension(0, BTN_HEIGHT));
        b.setMinimumSize(new Dimension(90, BTN_HEIGHT));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, BTN_HEIGHT));
        if (icon != null) {
            b.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
            b.setIconTextGap(6);
        }
        hover(b, LTO_BLUE, LTO_BLUE_H);
        return b;
    }

    public static JButton ghostButton(String text) {
        return ghostButton(text, null);
    }

    public static JButton ghostButton(String text, Icon icon) {
        JButton b = new JButton(text, icon);
        b.setBackground(WHITE);
        b.setForeground(SLATE_700);
        b.setFont(F_BTN);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new LineBorder(SLATE_200, 1));
        b.setMargin(BTN_INSETS);
        b.setPreferredSize(new Dimension(0, BTN_HEIGHT));
        b.setMinimumSize(new Dimension(90, BTN_HEIGHT));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, BTN_HEIGHT));
        if (icon != null) {
            b.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
            b.setIconTextGap(6);
        }
        hover(b, WHITE, SLATE_50);
        return b;
    }

    public static JButton dangerButton(String text) {
        return dangerButton(text, null);
    }

    public static JButton dangerButton(String text, Icon icon) {
        JButton b = new JButton(text, icon);
        b.setBackground(RED_100);
        b.setForeground(RED_800);
        b.setFont(F_BTN);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new LineBorder(SLATE_200, 1));
        b.setMargin(BTN_INSETS);
        b.setPreferredSize(new Dimension(0, BTN_HEIGHT));
        b.setMinimumSize(new Dimension(90, BTN_HEIGHT));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, BTN_HEIGHT));
        if (icon != null) {
            b.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
            b.setIconTextGap(6);
        }
        hover(b, RED_100, new Color(254, 243, 199));
        return b;
    }

    public static JButton successButton(String text) {
        return successButton(text, null);
    }

    public static JButton successButton(String text, Icon icon) {
        JButton b = new JButton(text, icon);
        b.setBackground(EMERALD_700);
        b.setForeground(WHITE);
        b.setFont(F_BTN);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setMargin(BTN_INSETS);
        b.setPreferredSize(new Dimension(0, BTN_HEIGHT));
        b.setMinimumSize(new Dimension(90, BTN_HEIGHT));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, BTN_HEIGHT));
        if (icon != null) {
            b.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
            b.setIconTextGap(6);
        }
        hover(b, EMERALD_700, new Color(6, 95, 70));
        return b;
    }

    /** Toolbar-style icon-only button (no text). */
    public static JButton iconButton(Icon icon, String toolTip) {
        JButton b = new JButton(icon);
        b.setBackground(WHITE);
        b.setForeground(SLATE_500);
        b.setFont(F_BTN);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new LineBorder(SLATE_200, 1));
        b.setMargin(new Insets(8, 12, 8, 12));
        b.setPreferredSize(new Dimension(BTN_HEIGHT, BTN_HEIGHT));
        b.setMinimumSize(new Dimension(BTN_HEIGHT, BTN_HEIGHT));
        b.setMaximumSize(new Dimension(BTN_HEIGHT, BTN_HEIGHT));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        if (toolTip != null) b.setToolTipText(toolTip);
        hover(b, WHITE, SLATE_50);
        return b;
    }

    /** Sidebar navigation button with leading icon and active/hover states. */
    public static JButton sidebarButton(String text, Icon icon) {
        JButton b = new JButton(text, icon);
        b.setBackground(new Color(0, 0, 0, 0));
        b.setForeground(SLATE_400);
        b.setFont(F_LABEL);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        b.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
        b.setIconTextGap(10);
        b.setBorder(new EmptyBorder(10, 16, 10, 16));
        b.setAlignmentX(0.0f);
        return b;
    }

    /** Marks a sidebar button as active. */
    public static void setSidebarActive(JButton b, boolean active) {
        if (active) {
            b.setBackground(LTO_BLUE);
            b.setForeground(WHITE);
            b.setOpaque(true);
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
        } else {
            b.setBackground(new Color(0, 0, 0, 0));
            b.setForeground(SLATE_400);
            b.setOpaque(false);
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
        }
    }

    private static final Color SLATE_600 = new Color(71, 85, 105);

    /** Subtle background shift on hover. */
    private static void hover(JButton b, Color normal, Color hoverC) {
        b.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { b.setBackground(hoverC); }
            @Override public void mouseExited(java.awt.event.MouseEvent e)  { b.setBackground(normal); }
        });
    }

    // ============================================================
    // Table styling — government reference
    // ============================================================
    public static void styleTable(javax.swing.JTable table) {
        table.setFont(F_TABLE);
        table.setRowHeight(32);
        table.setBackground(WHITE);
        table.setForeground(SLATE_900);
        table.setGridColor(SLATE_200);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(new Color(235, 245, 255));
        table.setSelectionForeground(SLATE_900);
        table.setFillsViewportHeight(true);
        table.setOpaque(true);
        table.setRowMargin(0);

        JTableHeaderStyle headerRenderer = new JTableHeaderStyle();
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.getTableHeader().setDefaultRenderer(headerRenderer);
        table.getTableHeader().setBackground(SLATE_50);
        table.getTableHeader().setForeground(SLATE_500);
        table.getTableHeader().setFont(F_TABLE_H);

        table.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(javax.swing.JTable t, Object value,
                    boolean sel, boolean focused, int row, int col) {
                Component c = super.getTableCellRendererComponent(t, value, sel, focused, row, col);
                if (!sel) {
                    c.setBackground(row % 2 == 0 ? WHITE : SLATE_50);
                    c.setForeground(SLATE_900);
                } else {
                    c.setBackground(new Color(235, 245, 255));
                    c.setForeground(SLATE_900);
                }
                if (c instanceof javax.swing.JComponent jc) {
                    jc.setBorder(new EmptyBorder(0, 12, 0, 12));
                }
                return c;
            }
        });
    }

    private static class JTableHeaderStyle extends javax.swing.table.DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(javax.swing.JTable t, Object value,
                boolean selected, boolean focused, int row, int column) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, selected, focused, row, column);
            l.setOpaque(true);
            l.setBackground(SLATE_50);
            l.setForeground(SLATE_500);
            l.setFont(F_TABLE_H);
            l.setBorder(new EmptyBorder(10, 12, 10, 12));
            l.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
            return l;
        }
    }

    public static void styleScroll(javax.swing.JScrollPane sp) {
        sp.setBorder(new LineBorder(SLATE_200, 1));
        sp.getViewport().setBackground(WHITE);
    }

    // ============================================================
    // Section header bar
    // ============================================================
    public static JPanel sectionHeaderBar(String title, Icon icon) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setBackground(SECTION_BG);
        p.setBorder(new EmptyBorder(9, 18, 9, 18));
        if (icon != null) {
            JLabel ic = new JLabel(icon);
            ic.setForeground(new Color(174, 194, 216));
            p.add(ic, BorderLayout.WEST);
        }
        JLabel t = new JLabel(title);
        t.setFont(F_SECTION);
        t.setForeground(WHITE);
        p.add(t, BorderLayout.CENTER);
        return p;
    }

    /** Simple section title label. */
    public static JLabel sectionTitle(String text) {
        JLabel t = new JLabel(text);
        t.setFont(F_SECTION);
        t.setForeground(SLATE_900);
        return t;
    }

    /** Subtitle / helper label. */
    public static JLabel helperLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(F_LABEL.deriveFont(Font.PLAIN, 10f));
        l.setForeground(SLATE_500);
        return l;
    }

    /** Banner card — clean white surface with subtle border. */
    public static JPanel bannerCard() {
        JPanel p = new JPanel(new BorderLayout(0, 0));
        p.setBackground(WHITE);
        p.setBorder(new MatteBorder(1, 1, 1, 1, SLATE_200));
        p.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(1, 1, 1, 1, SLATE_200),
            new EmptyBorder(14, 20, 14, 20)));
        return p;
    }

    /** Info banner — a left-aligned message strip with bg/text colors. */
    public static JPanel infoBanner(String message, Color bgColor, Color textColor) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setBackground(bgColor);
        p.setBorder(new EmptyBorder(10, 16, 10, 16));
        JLabel t = new JLabel(message);
        t.setFont(F_FIELD.deriveFont(Font.PLAIN, 12f));
        t.setForeground(textColor);
        p.add(t, BorderLayout.CENTER);
        return p;
    }

    // ============================================================
    // Icon-bearing helpers (kept from previous version)
    // ============================================================
    public static JLabel statusBadge(String text, Color color) {
        // deprecated alias — use statusBadge(text, bgColor, textColor)
        return statusBadge(text, color, WHITE);
    }

    public static JPanel sectionHeader(String title, Icon icon, String subtitle) {
        return sectionHeader(title, icon, subtitle, false);
    }

    /** 2-arg overload: section header bar with title + icon, no subtitle. */
    public static JPanel sectionHeader(String title, Icon icon) {
        return sectionHeader(title, icon, null, false);
    }

    /** 2-arg overload: section header bar with title + subtitle, no icon. */
    public static JPanel sectionHeader(String title, String subtitle) {
        return sectionHeader(title, null, subtitle, false);
    }

    private static JPanel sectionHeader(String title, Icon icon, String subtitle, boolean legacy) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setBackground(WHITE);
        p.setBorder(new EmptyBorder(0, 0, 12, 0));
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        if (icon != null) {
            JLabel ic = new JLabel(icon);
            ic.setForeground(SECTION_BG);
            row.add(ic, BorderLayout.WEST);
        }
        JLabel t = new JLabel(title);
        t.setFont(F_SECTION);
        t.setForeground(SECTION_BG);
        row.add(t, BorderLayout.CENTER);
        p.add(row, BorderLayout.NORTH);
        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel s = new JLabel(subtitle);
            s.setFont(F_LABEL.deriveFont(Font.PLAIN, 11f));
            s.setForeground(SLATE_500);
            s.setBorder(new EmptyBorder(2, 0, 0, 0));
            p.add(s, BorderLayout.SOUTH);
        }
        return p;
    }

    public static JPanel emptyStatePanel(Icon icon, String title, String subtitle) {
        JPanel panel = new JPanel(new java.awt.BorderLayout(0, 12));
        panel.setBackground(WHITE);
        panel.setBorder(new MatteBorder(1, 1, 1, 1, SLATE_200));
        panel.setBorder(BorderFactory.createCompoundBorder(
            new MatteBorder(1, 1, 1, 1, SLATE_200),
            new EmptyBorder(30, 30, 30, 30)));
        panel.setLayout(new java.awt.BorderLayout(0, 16));

        JPanel center = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 0, 0));
        center.setOpaque(false);
        if (icon != null) {
            JLabel ic = new JLabel(icon);
            ic.setForeground(SLATE_500);
            center.add(ic);
        }
        panel.add(center, BorderLayout.NORTH);

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        text.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel t = new JLabel(title);
        t.setFont(F_SECTION);
        t.setForeground(SLATE_900);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        text.add(t);
        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel s = new JLabel(subtitle);
            s.setFont(F_LABEL.deriveFont(Font.PLAIN, 11f));
            s.setForeground(SLATE_500);
            s.setAlignmentX(Component.CENTER_ALIGNMENT);
            text.add(s);
        }
        panel.add(text, BorderLayout.CENTER);
        return panel;
    }

    public static JPanel formGroupWithIcon(String labelText, Icon icon, Component field) {
        JPanel p = new JPanel(new java.awt.BorderLayout(4, 4));
        p.setBackground(WHITE);
        JPanel row = new JPanel(new java.awt.BorderLayout(8, 0));
        row.setOpaque(false);
        if (icon != null) {
            JLabel ic = new JLabel(icon);
            ic.setForeground(SLATE_500);
            row.add(ic, BorderLayout.WEST);
        }
        JLabel l = new JLabel(labelText);
        l.setFont(F_LABEL);
        l.setForeground(SLATE_700);
        row.add(l, BorderLayout.CENTER);
        p.add(row, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    public static JPanel buttonRow(JButton... buttons) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.setOpaque(false);
        for (JButton b : buttons) {
            p.add(b);
        }
        return p;
    }

    public static JPanel toolbarRow(JButton... buttons) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(0, 0, 8, 0));
        for (JButton b : buttons) {
            p.add(b);
        }
        return p;
    }

    /** Legacy alias — maps to statusBadge with white text on the given color. */
    public static JLabel infoChip(String text, Color color) {
        return statusBadge(text, color, WHITE);
    }
}
