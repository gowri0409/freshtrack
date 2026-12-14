package com.foodexpiry.notification;

import org.springframework.web.util.HtmlUtils;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Builds the branded HTML alert email. Uses tables and inline styles only, because that is
 * what Gmail, Outlook and phone mail apps render reliably. The logo is attached inline as "cid:logo".
 */
final class EmailTemplate {

    private static final String GREEN = "#16a34a";
    private static final String DARK_GREEN = "#14532d";
    private static final String CREAM = "#faf9f6";
    private static final String ORANGE = "#ea580c";
    private static final String ORANGE_BG = "#fff7ed";
    private static final String RED = "#dc2626";
    private static final String RED_BG = "#fef2f2";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private EmailTemplate() {}

    static String render(ExpiryAlert alert, String userName, String brand, String appUrl) {
        String base = appUrl.endsWith("/") ? appUrl.substring(0, appUrl.length() - 1) : appUrl;
        StringBuilder sections = new StringBuilder();
        if (!alert.expiringSoon().isEmpty()) {
            sections.append(section("⏳ Use these soon", ORANGE, ORANGE_BG, alert.expiringSoon()));
        }
        if (!alert.expired().isEmpty()) {
            sections.append(section("⚠️ Already expired — check &amp; discard", RED, RED_BG, alert.expired()));
        }
        String headline = alert.reminder() ? "Friendly reminder from your kitchen" : "Some food needs your attention";
        String preheader = esc(alert.subject());

        return """
            <!DOCTYPE html>
            <html><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>%1$s</title></head>
            <body style="margin:0;padding:0;background:%2$s;font-family:Segoe UI,Roboto,Helvetica,Arial,sans-serif;color:#1f2937;">
            <div style="display:none;max-height:0;overflow:hidden;opacity:0;">%3$s</div>
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:%2$s;padding:24px 12px;">
              <tr><td align="center">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:560px;background:#ffffff;border-radius:16px;overflow:hidden;box-shadow:0 2px 8px rgba(0,0,0,0.06);">
                  <tr><td align="center" style="background:linear-gradient(135deg,%4$s,%5$s);background-color:%4$s;padding:28px 24px;">
                    <img src="cid:logo" width="64" height="64" alt="%1$s" style="display:block;border:0;border-radius:14px;">
                    <div style="margin-top:10px;font-size:24px;font-weight:700;color:#ffffff;">%1$s</div>
                    <div style="font-size:13px;color:#dcfce7;font-style:italic;">Track Freshness. Reduce Waste.</div>
                  </td></tr>
                  <tr><td style="padding:28px 28px 8px;">
                    <div style="font-size:20px;font-weight:700;color:%5$s;">%6$s</div>
                    <p style="margin:8px 0 0;font-size:15px;line-height:1.5;color:#4b5563;">Hi %7$s, here's what's happening with your food.</p>
                  </td></tr>
                  <tr><td style="padding:8px 28px;">%8$s</td></tr>
                  <tr><td align="center" style="padding:20px 28px 8px;">
                    <a href="%9$s/inventory?status=EXPIRING_SOON" style="display:inline-block;background:%4$s;color:#ffffff;text-decoration:none;font-weight:600;font-size:15px;padding:12px 26px;border-radius:999px;">🥗 Open my kitchen</a>
                  </td></tr>
                  <tr><td align="center" style="padding:4px 28px 24px;font-size:13px;color:#6b7280;">
                    Used it or threw it away? Mark it in <a href="%9$s/inventory" style="color:%4$s;font-weight:600;">Inventory</a> to stop reminders.
                  </td></tr>
                  <tr><td style="background:%2$s;padding:18px 28px;font-size:12px;line-height:1.5;color:#6b7280;text-align:center;">
                    You get this because email alerts are on in %1$s.<br>
                    <a href="%9$s/settings" style="color:%4$s;">Change how often you're reminded</a>
                  </td></tr>
                </table>
              </td></tr>
            </table>
            </body></html>
            """.formatted(esc(brand), CREAM, preheader, GREEN, DARK_GREEN, headline, esc(userName),
                sections, esc(base));
    }

    private static String section(String title, String color, String bg, List<ExpiryAlert.Line> lines) {
        StringBuilder rows = new StringBuilder();
        for (ExpiryAlert.Line l : lines) {
            rows.append("""
                <tr><td style="padding:6px 0;">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:%1$s;border-left:5px solid %2$s;border-radius:10px;">
                    <tr>
                      <td style="padding:12px 14px;">
                        <div style="font-size:16px;font-weight:600;color:#111827;">%3$s</div>
                        <div style="font-size:13px;color:#6b7280;margin-top:2px;">%4$s</div>
                      </td>
                      <td align="right" style="padding:12px 14px;white-space:nowrap;">
                        <span style="display:inline-block;background:%2$s;color:#ffffff;font-size:12px;font-weight:700;padding:5px 10px;border-radius:999px;">%5$s</span>
                      </td>
                    </tr>
                  </table>
                </td></tr>
                """.formatted(bg, color, esc(l.name()), "Expiry date: " + l.expiryDate().format(DATE), badge(l.daysRemaining())));
        }
        return """
            <div style="font-size:14px;font-weight:700;color:%s;text-transform:uppercase;letter-spacing:.4px;margin:14px 0 4px;">%s</div>
            <table role="presentation" width="100%%" cellpadding="0" cellspacing="0">%s</table>
            """.formatted(color, title, rows);
    }

    private static String badge(long days) {
        if (days < 0) return -days == 1 ? "Expired yesterday" : "Expired " + (-days) + " days ago";
        if (days == 0) return "Expires TODAY";
        if (days == 1) return "Tomorrow";
        return days + " days left";
    }

    private static String esc(String s) {
        return s == null ? "" : HtmlUtils.htmlEscape(s);
    }
}
