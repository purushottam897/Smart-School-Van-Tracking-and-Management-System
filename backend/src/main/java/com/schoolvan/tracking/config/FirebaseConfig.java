package com.schoolvan.tracking.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Initializes Firebase Admin SDK only when FIREBASE_ENABLED=true and a valid service account file exists.
 * Never fabricates push delivery success when credentials are missing.
 */
@Component
public class FirebaseConfig {

    private static final Logger log = LoggerFactory.getLogger(FirebaseConfig.class);
    private final AppProperties appProperties;
    private boolean initialized = false;

    public FirebaseConfig(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @PostConstruct
    void init() {
        if (!appProperties.firebase().enabled()) {
            log.info("Firebase Cloud Messaging disabled (FIREBASE_ENABLED=false). In-app & WebSocket notifications remain active.");
            return;
        }
        String pathStr = appProperties.firebase().serviceAccountPath();
        if (pathStr == null || pathStr.isBlank()) {
            log.warn("FIREBASE_ENABLED=true but FIREBASE_SERVICE_ACCOUNT_PATH is blank. Push notifications skipped.");
            return;
        }
        Path path = Path.of(pathStr);
        if (!Files.exists(path)) {
            log.warn("Firebase service account file not found at {}. Push notifications disabled.", path.toAbsolutePath());
            return;
        }
        try (FileInputStream stream = new FileInputStream(path.toFile())) {
            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseOptions options = FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(stream))
                        .build();
                FirebaseApp.initializeApp(options);
            }
            initialized = true;
            log.info("Firebase Cloud Messaging initialized successfully.");
        } catch (Exception ex) {
            log.error("Failed to initialize Firebase Admin SDK: {}", ex.getMessage());
        }
    }

    public boolean isInitialized() {
        return initialized;
    }
}
