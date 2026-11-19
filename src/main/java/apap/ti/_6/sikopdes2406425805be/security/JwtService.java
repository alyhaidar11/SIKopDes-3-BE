package apap.ti._6.sikopdes2406425805be.security;

import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Date;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

@Component
public class JwtService {

    private final byte[] secret;

    public JwtService(@Value("${app.security.jwt-secret}") String jwtSecret) {
        byte[] bytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET minimal 32 karakter (256 bit) untuk HS256");
        }
        this.secret = bytes;
    }

    public Optional<AuthUser> parse(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);

            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm())) {
                return Optional.empty();
            }
            if (!jwt.verify(new MACVerifier(secret))) {
                return Optional.empty();
            }

            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date exp = claims.getExpirationTime();
            if (exp == null || exp.before(new Date())) {
                return Optional.empty();
            }

            String sub = claims.getSubject();
            String role = claims.getStringClaim("role");
            if (sub == null || sub.isBlank() || role == null) {
                return Optional.empty();
            }

            return Optional.of(new AuthUser(
                    sub,
                    claims.getStringClaim("username"),
                    claims.getStringClaim("nama"),
                    Role.valueOf(role.trim().toUpperCase(Locale.ROOT)),
                    claims.getStringClaim("anggotaId"),
                    claims.getStringClaim("geraiId"),
                    claims.getStringClaim("gudangId")));
        } catch (ParseException | JOSEException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}