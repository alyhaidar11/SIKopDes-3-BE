package apap.ti._6.sikopdes2406425805be.dto.common;

public record ApiResponse<T>(int status, String message, T data) {

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(200, message, data);
    }
}