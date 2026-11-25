package apap.ti._6.sikopdes2406425805be.dto.permintaangudang;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record PermintaanGudangCreateRequestDTO(
        @NotBlank(message = "geraiId tidak boleh kosong")
        String geraiId,

        @NotBlank(message = "gudangId tidak boleh kosong")
        String gudangId,

        @NotEmpty(message = "items tidak boleh kosong")
        List<@Valid @NotNull(message = "item tidak boleh null") PermintaanGudangItemRequestDTO> items,

        String catatan) {
}