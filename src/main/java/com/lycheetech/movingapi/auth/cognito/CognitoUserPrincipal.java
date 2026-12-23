package com.lycheetech.movingapi.auth.cognito;

import lombok.Getter;

/**
 * Represents the authenticated caller, derived from a verified AWS Cognito
 * ID token. Available in controllers/services via
 * {@code SecurityContextHolder} or
 * {@code @AuthenticationPrincipal CognitoUserPrincipal principal}.
 */
@Getter
public class CognitoUserPrincipal {

    private final String sub;
    private final String email;
    private final boolean emailVerified;

    public CognitoUserPrincipal(String sub, String email, boolean emailVerified) {
        this.sub = sub;
        this.email = email;
        this.emailVerified = emailVerified;
    }
}
