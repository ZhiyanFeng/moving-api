package com.lycheetech.movingapi.auth.cognito;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Converts a verified Cognito ID token ({@link Jwt}) into a Spring Security
 * {@link org.springframework.security.core.Authentication} whose principal is
 * a {@link CognitoUserPrincipal}, mirroring how the previous
 * FirebaseTokenAuthenticationFilter populated the security context from a
 * decoded Firebase ID token.
 * <p>
 * A plain {@link UsernamePasswordAuthenticationToken} is used (rather than
 * the default {@code JwtAuthenticationToken}) specifically so that
 * {@code @AuthenticationPrincipal CognitoUserPrincipal principal} resolves
 * directly in controllers, instead of callers having to unwrap claims out of
 * a raw {@link Jwt}.
 */
@Component
public class CognitoJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        CognitoUserPrincipal principal = new CognitoUserPrincipal(
                jwt.getSubject(),
                jwt.getClaimAsString("email"),
                Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified")));

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        authentication.setDetails(jwt);
        return authentication;
    }
}
