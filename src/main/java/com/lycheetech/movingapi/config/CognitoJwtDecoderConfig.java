package com.lycheetech.movingapi.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.util.List;

/**
 * Builds the {@link JwtDecoder} used to verify AWS Cognito ID tokens on every
 * incoming request (replaces the previous Firebase ID token verification via
 * {@code FirebaseAuth.verifyIdToken}).
 * <p>
 * Cognito exposes standard OIDC discovery at
 * {@code https://cognito-idp.<region>.amazonaws.com/<userPoolId>/.well-known/openid-configuration},
 * so {@link JwtDecoders#fromIssuerLocation} resolves the JWKS endpoint
 * automatically; the default validator chain is then extended with:
 * <ul>
 *   <li>an audience check against this app's Cognito app client id (Cognito,
 *       unlike many OIDC providers, does not fail validation itself if the
 *       token was issued to a different client)</li>
 *   <li>a {@code token_use == "id"} check, so an access token (which carries
 *       no {@code aud}/email claims) can never be mistaken for an ID token</li>
 * </ul>
 * <p>
 * The actual discovery/JWKS fetch is deferred to the first incoming request
 * (see {@link LazyCognitoJwtDecoder}) rather than performed eagerly while
 * building the bean, so the application (and tests) can still start up
 * without a reachable/configured Cognito user pool - mirroring how the
 * Firebase Admin SDK it replaces never made a network call until a token was
 * actually verified.
 */
@Configuration
public class CognitoJwtDecoderConfig {

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
    private String issuerUri;

    @Value("${cognito.client-id}")
    private String clientId;

    @Bean
    public JwtDecoder jwtDecoder() {
        return new LazyCognitoJwtDecoder(issuerUri, clientId);
    }

    private static final class LazyCognitoJwtDecoder implements JwtDecoder {

        private final String issuerUri;
        private final String clientId;
        private volatile NimbusJwtDecoder delegate;

        private LazyCognitoJwtDecoder(String issuerUri, String clientId) {
            this.issuerUri = issuerUri;
            this.clientId = clientId;
        }

        @Override
        public Jwt decode(String token) throws JwtException {
            return delegate().decode(token);
        }

        private NimbusJwtDecoder delegate() {
            NimbusJwtDecoder result = delegate;
            if (result == null) {
                synchronized (this) {
                    result = delegate;
                    if (result == null) {
                        result = (NimbusJwtDecoder) JwtDecoders.fromIssuerLocation(issuerUri);
                        result.setJwtValidator(buildValidator(issuerUri, clientId));
                        delegate = result;
                    }
                }
            }
            return result;
        }

        private static OAuth2TokenValidator<Jwt> buildValidator(String issuerUri, String clientId) {
            OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(issuerUri);
            OAuth2TokenValidator<Jwt> withAudience = jwt -> {
                List<String> audience = jwt.getAudience();
                if (audience != null && audience.contains(clientId)) {
                    return OAuth2TokenValidatorResult.success();
                }
                return OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "Required audience is missing", null));
            };
            OAuth2TokenValidator<Jwt> withTokenUse = new JwtClaimValidator<String>("token_use", "id"::equals);
            return new DelegatingOAuth2TokenValidator<>(withIssuer, withAudience, withTokenUse);
        }
    }
}
