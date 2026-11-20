package data_access;

import java.util.Optional;

import use_case.gateway.ProviderSettings;
import use_case.gateway.SettingsGateway;

public class LocalSettingsGateway implements SettingsGateway {

    @Override
    public void saveSettings(ProviderSettings settings) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public Optional<ProviderSettings> loadSettings() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

}
