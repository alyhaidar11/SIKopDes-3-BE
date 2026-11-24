package apap.ti._6.sikopdes2406425805be.dto.retur;

import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.MetodeRefund;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;

import java.time.LocalDateTime;

public record ReturResponseDTO(
        String id,
        String transaksiId,
        LocalDateTime tanggalRetur,
        String alasan,
        StatusRetur status,
        MetodeRefund metodeRefund,
        Long totalRefund,
        String dibuatOleh,
        String diputuskanOleh,
        LocalDateTime tanggalKeputusan,
        String alasanPenolakan) {

    public static ReturResponseDTO fromEntity(ReturPenjualan r) {
        return new ReturResponseDTO(
                r.getId(),
                r.getTransaksi().getId(),
                r.getTanggalRetur(),
                r.getAlasan(),
                r.getStatus(),
                r.getMetodeRefund(),
                r.getTotalRefund(),
                r.getDibuatOleh(),
                r.getDiputuskanOleh(),
                r.getTanggalKeputusan(),
                r.getAlasanPenolakan());
    }
}