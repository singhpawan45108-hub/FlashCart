package flashcart;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/auth")
class AuthController {
    private final Accounts accounts;
    private final BCryptPasswordEncoder passwords;
    private final JwtEncoder encoder;

    AuthController(Accounts accounts, BCryptPasswordEncoder passwords, JwtEncoder encoder) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.encoder = encoder;
    }

    record Credentials(@Pattern(regexp="[a-z0-9_]{3,30}") @NotNull String username,
                       @NotBlank @Size(min=8,max=72) String password) {}
    record Token(String token) {}

    @PostMapping("/register")
    @ResponseStatus(CREATED)
    void register(@Valid @RequestBody Credentials input) {
        if (input.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(BAD_REQUEST, "Password exceeds 72 bytes");
        try {
            accounts.save(new Account(input.username(), passwords.encode(input.password()), false));
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(CONFLICT, "Username taken");
        }
    }

    @PostMapping("/login")
    Token login(@Valid @RequestBody Credentials input) {
        var user = accounts.findByUsername(input.username())
            .filter(a -> passwords.matches(input.password(), a.passwordHash))
            .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Invalid credentials"));
        var now = Instant.now();
        var claims = JwtClaimsSet.builder().subject(user.username).issuedAt(now)
            .expiresAt(now.plusSeconds(3600)).claim("scope", user.admin ? "admin" : "customer").build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return new Token(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue());
    }
}
