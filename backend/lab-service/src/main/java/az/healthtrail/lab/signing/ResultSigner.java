package az.healthtrail.lab.signing;

import az.healthtrail.lab.result.LabReport;
import az.healthtrail.lab.result.Observation;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Signature;
import java.util.Base64;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Signs a lab report so anyone can later check that nobody changed it: not the values, not the patient, not the lab.
 * The signature covers a fixed text form of the report ({@link #canonicalForm}), signed with SHA256withRSA.
 */
@Component
@RequiredArgsConstructor
public class ResultSigner {

    static final String ALGORITHM = "SHA256withRSA";

    private final LabSigningKey key;

    public String keyId() {
        return key.getKeyId();
    }

    public String sign(LabReport report) {
        try {
            Signature signature = Signature.getInstance(ALGORITHM);
            signature.initSign(key.getPrivateKey());
            signature.update(canonicalForm(report).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature.sign());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not sign lab report " + report.getId(), e);
        }
    }

    /** True if the report still matches its signature and was signed with this service's key. */
    public boolean verify(LabReport report) {
        if (!key.getKeyId().equals(report.getSigningKeyId())) {
            return false;
        }
        try {
            Signature signature = Signature.getInstance(ALGORITHM);
            signature.initVerify(key.getPublicKey());
            signature.update(canonicalForm(report).getBytes(StandardCharsets.UTF_8));
            return signature.verify(Base64.getUrlDecoder().decode(report.getSignature()));
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * One line per fact, in a fixed order. Numbers are written without trailing zeros, so 7.20 and 7.2 sign the same.
     * Changing this format makes existing signatures invalid: add a new version line instead.
     */
    public static String canonicalForm(LabReport report) {
        StringBuilder text = new StringBuilder("healthtrail-lab-result/v1\n")
                .append("report=").append(report.getId()).append('\n')
                .append("patient=").append(report.getPatientId()).append('\n')
                .append("lab=").append(report.getLabId()).append('\n')
                .append("performer=").append(report.getPerformerId()).append('\n')
                .append("issued=").append(report.getIssuedAt()).append('\n')
                .append("tests=").append(String.join(",", report.getTestIds())).append('\n');
        for (Observation o : report.getObservations()) {
            text.append("obs=").append(o.getLoinc()).append('|').append(plain(o.getValue())).append('|')
                    .append(o.getUnit()).append('|').append(o.getInterpretation()).append('\n');
        }
        return text.toString();
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
