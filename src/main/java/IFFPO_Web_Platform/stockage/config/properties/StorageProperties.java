package IFFPO_Web_Platform.stockage.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "storage")
public class StorageProperties {
    private String provider = "B2";
    private String localPath = "";

    public String getProvider() { return provider == null || provider.isBlank() ? "B2" : provider; }
    public void setProvider(String provider) { this.provider = provider == null || provider.isBlank() ? "B2" : provider.trim().toUpperCase(java.util.Locale.ROOT); }
    public String getLocalPath() { return localPath; }
    public void setLocalPath(String localPath) { this.localPath = localPath; }
}
