package az.healthtrail.lab.signing;

import az.healthtrail.lab.common.LabProperties;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.HexFormat;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/** The RSA key pair lab-service signs results with. Its id is the start of the SHA-256 of the public key. */
@Slf4j
@Getter
@Component
public class LabSigningKey {

    private final RSAPrivateCrtKey privateKey;
    private final PublicKey publicKey;
    private final String keyId;

    public LabSigningKey(LabProperties properties) throws GeneralSecurityException {
        this.privateKey = StringUtils.hasText(properties.signingKey()) ? parse(properties.signingKey()) : generate();
        this.publicKey = KeyFactory.getInstance("RSA")
                .generatePublic(new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent()));
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(publicKey.getEncoded());
        this.keyId = HexFormat.of().formatHex(digest, 0, 8);
    }

    private static RSAPrivateCrtKey parse(String text) throws GeneralSecurityException {
        String base64 = text.replaceAll("-----(BEGIN|END) PRIVATE KEY-----", "").replaceAll("\\s", "");
        return (RSAPrivateCrtKey) KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
    }

    private static RSAPrivateCrtKey generate() throws GeneralSecurityException {
        log.warn("healthtrail.lab.signing-key is not set: generated a temporary key. Results published before a "
                + "restart will not verify. Set LAB_SIGNING_KEY in production.");
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return (RSAPrivateCrtKey) generator.generateKeyPair().getPrivate();
    }
}
