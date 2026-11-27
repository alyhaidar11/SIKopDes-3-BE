package apap.ti._6.sikopdes2406425805be.dto.mutasistok;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PenerimaanStokRequestDTO(
        @NotBlank(message = "geraiId wajib diisi")
        String geraiId,

        @NotBlank(message = "referensiId wajib diisi")
        @Size(max = 255, message = "referensiId maksimal 255 karakter")
        String referensiId,

        @Size(max = 500, message = "keterangan maksimal 500 karakter")
        String keterangan,

        @NotEmpty(message = "items minimal 1")
        @Valid
        List<@NotNull(message = "item tidak boleh null") @Valid ItemDTO> items) {

    public record ItemDTO(
            @NotBlank(message = "produkId wajib diisi")
            String produkId,

            @NotNull(message = "jumlah wajib diisi")
            @Positive(message = "jumlah harus lebih dari 0")
            Integer jumlah) {
    }
}