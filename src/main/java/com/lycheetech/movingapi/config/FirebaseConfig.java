package com.lycheetech.movingapi.config;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exposes {@link FirebaseAuth} for verifying incoming Firebase ID tokens.
 * <p>
 * The underlying {@link FirebaseApp} is created once in
 * {@link com.lycheetech.movingapi.notification.config.FirebaseConfig}
 * (the Firebase Admin SDK only allows a single default app per JVM, and the
 * notification module also needs a {@code FirebaseMessaging} client built
 * from the same app) and simply injected here.
 */
@Configuration("firebaseAuthConfig")
public class FirebaseConfig {

    @Bean
    public FirebaseAuth firebaseAuth(FirebaseApp firebaseApp) {
        return FirebaseAuth.getInstance(firebaseApp);
    }
}
