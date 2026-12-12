package az.healthtrail.identity.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * The RSA key pair that signs access tokens. The private half stays here; the public half is published at
 * {@code /.well-known/jwks.json} so the gateway and other services can check tokens on their own.
 */
@Slf4j
@Getter
@Component
public class SigningKey {

    private final RSAKey jwk;

    public SigningKey(AuthProperties properties) throws GeneralSecurityException, JOSEException {
        RSAPrivateCrtKey privateKey = StringUtils.hasText(properties.privateKey())
                ? parse(properties.privateKey())
                : generate();
        RSAPublicKey publicKey = (RSAPublicKey) KeyFactory.getInstance("RSA")
                .generatePublic(new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent()));
        RSAKey key = new RSAKey.Builder(publicKey).privateKey(privateKey).keyUse(KeyUse.SIGNATURE).build();
        this.jwk = new RSAKey.Builder(key).keyID(key.computeThumbprint().toString()).build();
    }

    public RSAPublicKey publicKey() throws JOSEException {
        return jwk.toRSAPublicKey();
    }

    private static RSAPrivateCrtKey parse(String text) throws GeneralSecurityException {
        String base64 = text.replaceAll("-----(BEGIN|END) PRIVATE KEY-----", "").replaceAll("\\s", "");
        return (RSAPrivateCrtKey) KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
    }

    private static RSAPrivateCrtKey generate() throws GeneralSecurityException {
        log.warn("healthtrail.auth.private-key is not set: generated a temporary signing key. "
                + "Tokens stop working after a restart. Set JWT_PRIVATE_KEY in production.");
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return (RSAPrivateCrtKey) generator.generateKeyPair().getPrivate();
    }
}
