package com.foodexpiry.notification;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EmailTemplateTest {

    private final ExpiryAlert alert = new ExpiryAlert(
            List.of(new ExpiryAlert.Line("Milk <b>&</b>", LocalDate.of(2026, 12, 15), 1)),
            List.of(new ExpiryAlert.Line("Bread", LocalDate.of(2026, 12, 12), -2)),
            true);

    @Test
    void rendersBrandingItemsAndLinks() {
        String html = EmailTemplate.render(alert, "Sri", "FreshTrack", "http://localhost:5173/");
        assertThat(html).contains("cid:logo", "FreshTrack", "Track Freshness. Reduce Waste.", "Hi Sri",
                "Friendly reminder", "Tomorrow", "Expired 2 days ago", "Expiry date: 15 Dec 2026",
                "href=\"http://localhost:5173/inventory?status=EXPIRING_SOON\"", "http://localhost:5173/settings");
    }

    @Test
    void escapesUserTextSoItCannotInjectHtml() {
        String html = EmailTemplate.render(alert, "<script>x</script>", "FreshTrack", "http://localhost:5173");
        assertThat(html).doesNotContain("<script>x</script>", "Milk <b>");
        assertThat(html).contains("Milk &lt;b&gt;&amp;&lt;/b&gt;", "&lt;script&gt;");
    }

    @Test
    void reminderSubjectCountsItems() {
        assertThat(alert.subject()).isEqualTo("Reminder: ⏳ 1 food item expiring soon, 1 expired");
    }
}
