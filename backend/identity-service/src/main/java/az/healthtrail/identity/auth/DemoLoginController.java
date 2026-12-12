package az.healthtrail.identity.auth;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** "Try as patient / doctor / lab" buttons. Missing (404) when demo login is turned off. */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@ConditionalOnBooleanProperty("healthtrail.auth.demo-login")
public class DemoLoginController {

    private final DemoLoginService demo;

    @GetMapping("/demo-accounts")
    public List<UserDto> demoAccounts() {
        return demo.demoAccounts();
    }

    @PostMapping("/demo-login")
    public TokenResponse demoLogin(@Valid @RequestBody DemoLoginRequest request) {
        return demo.logInAs(request.userId());
    }
}
