package apap.ti._6.sikopdes2406425805be.dto.common;

import java.time.LocalDateTime;

public record ApiResponse<T>(int status, String message, LocalDateTime timestamp, T data) {

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(200, message, LocalDateTime.now(), data);
    }

    public static <T> ApiResponse<T> created(String message, T data) {
        return new ApiResponse<>(201, message, LocalDateTime.now(), data);
    }
}