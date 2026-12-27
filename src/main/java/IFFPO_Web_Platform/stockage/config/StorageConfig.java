package IFFPO_Web_Platform.stockage.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({StorageProperties.class, B2Properties.class})
public class StorageConfig {
}
