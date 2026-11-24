package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import use_case.gateway.ProviderSettings;

/** Only OS-independent behaviour; the real keyring is not touched for valid input. */
class LocalSettingsGatewayTest {

    @Test
    void saveRejectsNullBaseUrl() {
        assertEquals("baseUrl missing", assertThrows(NullPointerException.class,
                () -> new LocalSettingsGateway().saveSettings(new ProviderSettings(null, "m", "k"))).getMessage());
    }

    @Test
    void saveRejectsNullModelName() {
        assertEquals("modelName missing", assertThrows(NullPointerException.class,
                () -> new LocalSettingsGateway().saveSettings(new ProviderSettings("u", null, "k"))).getMessage());
    }

    @Test
    void saveRejectsNullApiKey() {
        assertEquals("apiKey missing", assertThrows(NullPointerException.class,
                () -> new LocalSettingsGateway().saveSettings(new ProviderSettings("u", "m", null))).getMessage());
    }
}
