package apap.ti._6.sikopdes2406425805be.dto.permintaangudang;

import java.util.List;

public record PermintaanGudangListResponseDTO(
        String nomor,
        String gudang,
        List<PermintaanGudangListItemDTO> items,
        String status,
        String statusPengiriman,
        String nomorPengiriman,
        String tanggal) {
}