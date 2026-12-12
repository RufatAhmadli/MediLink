package az.healthtrail.identity.security;

import com.nimbusds.jose.jwk.JWKSet;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Publishes the public signing key, so other services can check access tokens without calling identity. */
@RestController
@RequiredArgsConstructor
public class JwksController {

    private final SigningKey key;

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> jwks() {
        return new JWKSet(key.getJwk().toPublicJWK()).toJSONObject();
    }
}
