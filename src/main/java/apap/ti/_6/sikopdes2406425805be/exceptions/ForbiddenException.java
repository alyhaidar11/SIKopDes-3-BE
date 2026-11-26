package apap.ti._6.sikopdes2406425805be.exceptions;

import org.springframework.http.HttpStatus;

public class ForbiddenException extends AppException {

    public ForbiddenException() {
        super("Anda tidak memiliki akses ke resource ini", HttpStatus.FORBIDDEN);
    }

    public ForbiddenException(String message) {
        super(message, HttpStatus.FORBIDDEN);
    }
}