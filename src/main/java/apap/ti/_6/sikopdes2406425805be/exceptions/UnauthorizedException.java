package apap.ti._6.sikopdes2406425805be.exceptions;

import org.springframework.http.HttpStatus;

public class UnauthorizedException extends AppException {

    public UnauthorizedException() {
        super("Token tidak ada atau tidak valid", HttpStatus.UNAUTHORIZED);
    }
}