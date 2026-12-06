package view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import view.components.MessageBanner;

/** Tests for {@link TopicBanner}: which graph banners offer Retry. */
class TopicBannerTest {

    /** A failed expansion names the concept, says the graph is unchanged and offers Retry. */
    @Test
    void errorDuringAnExpansionOffersRetry() {
        TopicBanner banner = TopicBanner.forError("Couldn't reach the AI service", "Subgroups");

        assertEquals(MessageBanner.Kind.ERROR, banner.kind());
        assertEquals("Couldn't expand “Subgroups”. Couldn't reach the AI service. Your graph hasn't changed.",
                banner.text());
        assertTrue(banner.offersRetry());
    }

    /** An error with no expansion running is shown as it is, without Retry. */
    @Test
    void errorWithoutAnExpansionOffersNoRetry() {
        TopicBanner banner = TopicBanner.forError("No topic is open", null);

        assertEquals(MessageBanner.Kind.ERROR, banner.kind());
        assertEquals("No topic is open", banner.text());
        assertFalse(banner.offersRetry());
    }

    /** A save warning is a warning about the save, never a failed expansion. */
    @Test
    void saveWarningIsAWarningWithoutRetry() {
        TopicBanner banner = TopicBanner.forSaveWarning("Couldn't save your changes");

        assertEquals(MessageBanner.Kind.WARNING, banner.kind());
        assertEquals("Couldn't save your changes. " + TopicBanner.NOT_SAVED, banner.text());
        assertFalse(banner.offersRetry());
    }
}
