package apap.ti._6.sikopdes2406425805be.dto.penjualan;

import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;

import java.time.LocalDateTime;

public record ReturRingkasResponseDTO(
        String id,
        LocalDateTime tanggalRetur,
        StatusRetur status,
        Long totalRefund) {

    public static ReturRingkasResponseDTO fromEntity(ReturPenjualan retur) {
        return new ReturRingkasResponseDTO(
                retur.getId(),
                retur.getTanggalRetur(),
                retur.getStatus(),
                retur.getTotalRefund());
    }
}