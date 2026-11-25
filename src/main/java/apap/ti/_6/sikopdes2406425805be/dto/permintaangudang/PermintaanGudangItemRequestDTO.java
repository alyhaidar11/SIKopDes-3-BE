package apap.ti._6.sikopdes2406425805be.dto.permintaangudang;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PermintaanGudangItemRequestDTO(
        @NotBlank(message = "produkId tidak boleh kosong")
        String produkId,

        @NotNull(message = "jumlahDiminta wajib diisi")
        @Min(value = 1, message = "jumlahDiminta harus lebih dari 0")
        Integer jumlahDiminta) {
}