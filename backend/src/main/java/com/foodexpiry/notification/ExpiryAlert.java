package com.foodexpiry.notification;

import java.time.LocalDate;
import java.util.List;

/** A digest for one user: everything they have not yet been alerted about. */
public record ExpiryAlert(List<Line> expiringSoon, List<Line> expired, boolean reminder) {

    public ExpiryAlert(List<Line> expiringSoon, List<Line> expired) {
        this(expiringSoon, expired, false);
    }

    public record Line(String name, LocalDate expiryDate, long daysRemaining) {
        String describe() {
            if (daysRemaining < 0) {
                long ago = -daysRemaining;
                return name + " - expired " + ago + (ago == 1 ? " day ago" : " days ago");
            }
            if (daysRemaining == 0) return name + " - expires today";
            return name + " - expires in " + daysRemaining + (daysRemaining == 1 ? " day" : " days")
                    + " (" + expiryDate + ")";
        }
    }

    public int size() {
        return expiringSoon.size() + expired.size();
    }

    public String subject() {
        String prefix = reminder ? "Reminder: " : "";
        if (!expired.isEmpty() && expiringSoon.isEmpty()) {
            return prefix + "⚠️ " + count(expired.size()) + " expired";
        }
        return prefix + "⏳ " + count(expiringSoon.size()) + " expiring soon"
                + (expired.isEmpty() ? "" : ", " + expired.size() + " expired");
    }

    private static String count(int n) {
        return n == 1 ? "1 food item" : n + " food items";
    }

    /** Plain-text version of the email, for mail apps that do not show HTML. */
    public String longText(String userName, String brand) {
        StringBuilder sb = new StringBuilder("Hi ").append(userName).append(",\n\n");
        if (!expiringSoon.isEmpty()) {
            sb.append("These items are expiring soon - use them first:\n");
            expiringSoon.forEach(l -> sb.append("  • ").append(l.describe()).append('\n'));
            sb.append('\n');
        }
        if (!expired.isEmpty()) {
            sb.append("These items have expired - please check and discard them safely:\n");
            expired.forEach(l -> sb.append("  • ").append(l.describe()).append('\n'));
            sb.append('\n');
        }
        sb.append("Open ").append(brand).append(" to mark items as used or wasted.\n\n- ").append(brand)
          .append(" - Track Freshness. Reduce Waste.");
        return sb.toString();
    }
}
