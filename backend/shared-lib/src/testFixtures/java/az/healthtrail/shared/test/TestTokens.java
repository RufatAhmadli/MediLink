package az.healthtrail.shared.test;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.function.Consumer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * Access tokens for service tests, without running identity-service. {@code @Import(TestTokens.class)} replaces
 * the service's JWKS-based decoder with one that trusts a throwaway test key, then mint tokens like identity does:
 * <pre>{@code mvc.perform(get("/api/lab/results").header("Authorization", tokens.bearer(tokens.labStaff("ls-nur", "lab-nur"))))}</pre>
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestTokens {

    public static final String ISSUER = "healthtrail-identity";

    private final RSAKey key;
    private final NimbusJwtEncoder encoder;

    public TestTokens() throws NoSuchAlgorithmException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        key = new RSAKey.Builder((RSAPublicKey) pair.getPublic())
                .privateKey((RSAPrivateKey) pair.getPrivate()).keyID("test-key").build();
        encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
    }

    @Bean
    JwtDecoder testJwtDecoder() throws Exception {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(ISSUER)));
        return decoder;
    }

    public String patient(String patientId) {
        return token(c -> c.subject("u-" + patientId).claim("role", "PATIENT").claim("pid", patientId).claim("name", "Test Patient"));
    }

    public String doctor(String practitionerId, String clinicId) {
        return token(c -> c.subject("u-" + practitionerId).claim("role", "DOCTOR").claim("pid", practitionerId)
                .claim("org", clinicId).claim("name", "Test Doctor"));
    }

    public String labStaff(String labStaffId, String labId) {
        return token(c -> c.subject("u-" + labStaffId).claim("role", "LAB_STAFF").claim("pid", labStaffId)
                .claim("org", labId).claim("name", "Test Lab Staff"));
    }

    /** A valid token (right issuer, 15 minutes) that {@code claims} can change, e.g. to make it expired. */
    public String token(Consumer<JwtClaimsSet.Builder> claims) {
        Instant now = Instant.now();
        JwtClaimsSet.Builder builder = JwtClaimsSet.builder()
                .issuer(ISSUER).issuedAt(now).expiresAt(now.plus(15, ChronoUnit.MINUTES));
        claims.accept(builder);
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(key.getKeyID()).build();
        return encoder.encode(JwtEncoderParameters.from(header, builder.build())).getTokenValue();
    }

    public String bearer(String token) {
        return "Bearer " + token;
    }
}
