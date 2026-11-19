package apap.ti._6.sikopdes2406425805be.dto.common;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record BatchIdsRequestDTO(
        @NotNull(message = "ids wajib diisi")
        List<String> ids) {
}