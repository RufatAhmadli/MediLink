package az.healthtrail.identity.auth;

import az.healthtrail.identity.account.Person;
import az.healthtrail.identity.account.UserAccount;
import az.healthtrail.identity.security.AuthProperties;
import az.healthtrail.identity.security.SigningKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Creates access tokens (signed JWTs) and refresh tokens (random strings, stored only as a hash). */
@Service
@RequiredArgsConstructor
public class TokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final JwtEncoder encoder;
    private final SigningKey key;
    private final AuthProperties properties;
    private final Clock clock;

    /**
     * Claims other services rely on: {@code sub} = account id, {@code role} = PATIENT / DOCTOR / LAB_STAFF,
     * {@code pid} = person id, {@code org} = clinic or lab (doctors and lab staff only).
     */
    public String accessToken(UserAccount account, Person person) {
        Instant now = clock.instant();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(account.getId())
                .issuedAt(now)
                .expiresAt(now.plus(properties.accessTokenTtl()))
                .claim("role", account.getRole().name())
                .claim("pid", person.id())
                .claim("name", person.name());
        if (person.organizationId() != null) {
            claims.claim("org", person.organizationId());
        }
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(key.getJwk().getKeyID()).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }

    public long accessTokenSeconds() {
        return properties.accessTokenTtl().toSeconds();
    }

    public Instant refreshTokenExpiry() {
        return clock.instant().plus(properties.refreshTokenTtl());
    }

    /** 256 random bits, URL-safe. Given to the client once; only {@link #hash} of it is stored. */
    public String newRefreshToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String hash(String refreshToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(refreshToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is always available", e);
        }
    }
}
