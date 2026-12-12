package az.healthtrail.identity.me;

import az.healthtrail.shared.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in user's own account. Needs an access token. */
@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final MeService me;

    @GetMapping
    public MeDto me(CurrentUser user) {
        return me.me(user.accountId());
    }
}
