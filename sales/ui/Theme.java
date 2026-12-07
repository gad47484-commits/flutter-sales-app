package frontend.sales.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Visual identity: colors, fonts, spacing and formatting helpers shared by all Sales screens. */
public final class Theme {
    private Theme() {}

    public static final Color PRIMARY_DARK = new Color(0x123B46);
    public static final Color PRIMARY = new Color(0x176477);
    public static final Color ACCENT = new Color(0x159D8C);
    public static final Color BG = new Color(0xF4F7F9);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(0x263746);
    public static final Color TEXT2 = new Color(0x778692);
    public static final Color BORDER = new Color(0xE4EAEE);
    public static final Color SUCCESS = new Color(0x16A36A);
    public static final Color WARNING = new Color(0xE7A23B);
    public static final Color DANGER = new Color(0xD94B52);
    public static final Color INFO = new Color(0x3988D6);
    public static final Color SIDEBAR_HOVER = new Color(0x1A4853);
    public static final Color SIDEBAR_ACTIVE = new Color(0x1F5866);
    public static final Color ROW_HOVER = new Color(0xF4F9F9);
    public static final Color ROW_SELECTED = new Color(0xE2F4F1);

    public static final int SIDEBAR_W = 230, TOPBAR_H = 68, PAD = 24, GAP = 16, BTN_H = 42,
            FIELD_H = 42, ROW_H = 46, R_CARD = 12, R_CTRL = 8;

    public static final String CURRENCY = "EGP";

    private static final String FAMILY = pickFamily();

    private static String pickFamily() {
        Set<String> have = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String f : new String[]{"Cairo", "Noto Sans", "Segoe UI", "Helvetica Neue", "Arial"}) {
            if (have.contains(f)) return f;
        }
        return Font.SANS_SERIF;
    }

    public static Font plain(float size) { return new Font(FAMILY, Font.PLAIN, 1).deriveFont(size); }
    public static Font bold(float size) { return new Font(FAMILY, Font.BOLD, 1).deriveFont(size); }

    public static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    public static String num(double v) { return new DecimalFormat("#,##0.00").format(v); }
    public static String money(double v) { return CURRENCY + " " + num(v); }

    public static Color statusColor(String s) {
        if (s == null) return TEXT2;
        switch (s) {
            case "Paid": case "Completed": return SUCCESS;
            case "Partial": case "Pending": return WARNING;
            case "Unpaid": case "Cancelled": return DANGER;
            default: return INFO;
        }
    }
}
