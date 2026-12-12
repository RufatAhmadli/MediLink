package az.healthtrail.identity.auth;

import az.healthtrail.identity.account.Person;
import az.healthtrail.identity.account.PersonLookup;
import az.healthtrail.identity.account.RefreshToken;
import az.healthtrail.identity.account.RefreshTokenRepository;
import az.healthtrail.identity.account.UserAccount;
import az.healthtrail.identity.account.UserAccountRepository;
import az.healthtrail.shared.web.UnauthorizedException;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Login, token refresh and logout. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    /** Same message for unknown email and wrong password, so attackers cannot find out which emails exist. */
    private static final String BAD_CREDENTIALS = "Email or password is incorrect";
    private static final String BAD_REFRESH = "Session expired, please log in again";

    private final UserAccountRepository accounts;
    private final RefreshTokenRepository refreshTokens;
    private final PersonLookup people;
    private final TokenService tokens;
    private final PasswordEncoder passwordEncoder;
    private final AuthMapper mapper;
    private final Clock clock;

    /** A real hash to compare against when the email is unknown, so both cases take the same time. */
    private String dummyHash;

    public TokenResponse login(LoginRequest request) {
        UserAccount account = accounts.findByEmail(UserAccount.normalizeEmail(request.email())).orElse(null);
        if (account == null) {
            passwordEncoder.matches(request.password(), dummyHash());
            throw new UnauthorizedException(BAD_CREDENTIALS);
        }
        if (!passwordEncoder.matches(request.password(), account.getPasswordHash()) || !account.isEnabled()) {
            throw new UnauthorizedException(BAD_CREDENTIALS);
        }
        return startSession(account);
    }

    /**
     * Swaps a refresh token for a new pair. A token that was already used means it was stolen.
     * The 401 must not roll back, or the revocation of the stolen login would be undone.
     */
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public TokenResponse refresh(RefreshRequest request) {
        Instant now = clock.instant();
        RefreshToken current = refreshTokens.findByTokenHash(tokens.hash(request.refreshToken()))
                .orElseThrow(() -> new UnauthorizedException(BAD_REFRESH));
        if (current.getRevokedAt() != null) {
            log.warn("Reused refresh token for account {}: revoking its whole login", current.getUser().getId());
            refreshTokens.revokeFamily(current.getFamilyId(), now);
            throw new UnauthorizedException(BAD_REFRESH);
        }
        UserAccount account = current.getUser();
        if (!current.isUsable(now) || !account.isEnabled()) {
            throw new UnauthorizedException(BAD_REFRESH);
        }
        current.revoke(now);
        String next = tokens.newRefreshToken();
        refreshTokens.save(current.rotate(tokens.hash(next), tokens.refreshTokenExpiry()));
        return response(account, next);
    }

    /** Ends this login on this device. Unknown tokens are ignored: logging out twice is fine. */
    public void logout(RefreshRequest request) {
        refreshTokens.findByTokenHash(tokens.hash(request.refreshToken()))
                .ifPresent(t -> refreshTokens.revokeFamily(t.getFamilyId(), clock.instant()));
    }

    /** Opens a new login for an account whose identity is already proven (password, sign up or demo). */
    TokenResponse startSession(UserAccount account) {
        account.setLastLoginAt(clock.instant());
        String refreshToken = tokens.newRefreshToken();
        refreshTokens.save(RefreshToken.issue(account, tokens.hash(refreshToken), tokens.refreshTokenExpiry()));
        return response(account, refreshToken);
    }

    private TokenResponse response(UserAccount account, String refreshToken) {
        Person person = people.forAccount(account)
                .orElseThrow(() -> new IllegalStateException("Account " + account.getId() + " has no profile"));
        return new TokenResponse(tokens.accessToken(account, person), "Bearer", tokens.accessTokenSeconds(),
                refreshToken, mapper.toDto(account, person));
    }

    private String dummyHash() {
        if (dummyHash == null) {
            dummyHash = passwordEncoder.encode("not-a-real-password");
        }
        return dummyHash;
    }
}
