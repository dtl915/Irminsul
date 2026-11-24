package data_access;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;

import use_case.exceptions.RepositoryException;
import use_case.gateway.ProviderSettings;
import use_case.gateway.SettingsGateway;
import com.github.javakeyring.Keyring;
import com.github.javakeyring.PasswordAccessException;

public class LocalSettingsGateway implements SettingsGateway {

    private static final String KEYRING_SERVICE = "irminsul";
    private static final String ACCOUNT = "provider-settings";
    private static final String BASE_URL = "BASE_URL";
    private static final String MODEL_NAME = "MODEL_NAME";
    private static final String API_KEY = "API_KEY";

    @Override
    public void saveSettings(ProviderSettings settings) {
        Objects.requireNonNull(settings.baseUrl(), "baseUrl missing");
        Objects.requireNonNull(settings.modelName(), "modelName missing");
        Objects.requireNonNull(settings.apiKey(), "apiKey missing");

        try (Keyring keyring = Keyring.create()) {
            Properties p = new Properties();
            p.setProperty(BASE_URL, settings.baseUrl());
            p.setProperty(MODEL_NAME, settings.modelName());
            p.setProperty(API_KEY, settings.apiKey());
            StringWriter out = new StringWriter();
            p.store(out, null);

            keyring.setPassword(KEYRING_SERVICE, ACCOUNT, out.toString());
        } catch (Exception e) {
            throw new RepositoryException("Failed to save settings", e);
        }

    }

    @Override
    public Optional<ProviderSettings> loadSettings() {
        try (Keyring keyring = Keyring.create()) {
            String text = keyring.getPassword(KEYRING_SERVICE, ACCOUNT);
            if (text == null) {
                return Optional.empty();
            }
            Properties p = new Properties();
            StringReader in = new StringReader(text);
            p.load(in);
            ProviderSettings settings = new ProviderSettings(
                    Objects.requireNonNull(p.getProperty(BASE_URL), "Base URL missing"),
                    Objects.requireNonNull(p.getProperty(MODEL_NAME), "Model Name Missing"),
                    Objects.requireNonNull(p.getProperty(API_KEY), "API Key Missing"));
            return Optional.of(settings);

        } catch (PasswordAccessException e) {
            return Optional.empty();
        } catch (Exception e) {
            throw new RepositoryException("Failed to load settings", e);
        }
    }

}
