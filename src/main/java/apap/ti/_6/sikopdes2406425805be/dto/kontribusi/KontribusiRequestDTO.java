package apap.ti._6.sikopdes2406425805be.dto.kontribusi;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record KontribusiRequestDTO(
        @NotNull(message = "tahun wajib diisi")
        Integer tahun,

        @NotNull(message = "anggotaIds wajib diisi")
        List<String> anggotaIds) {
}