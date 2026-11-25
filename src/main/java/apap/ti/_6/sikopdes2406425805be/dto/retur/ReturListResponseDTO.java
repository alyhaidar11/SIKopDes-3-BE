package apap.ti._6.sikopdes2406425805be.dto.retur;

import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.MetodeRefund;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;

import java.time.LocalDateTime;

public record ReturListResponseDTO(
        String id,
        String transaksiId,
        String geraiId,
        String kodeGerai,
        String namaGerai,
        String anggotaId,
        LocalDateTime tanggalRetur,
        StatusRetur status,
        MetodeRefund metodeRefund,
        Long totalRefund,
        String alasan,
        String dibuatOleh) {

    public static ReturListResponseDTO fromEntity(ReturPenjualan r) {
        return new ReturListResponseDTO(
                r.getId(),
                r.getTransaksi().getId(),
                r.getTransaksi().getGerai().getId(),
                r.getTransaksi().getGerai().getKodeGerai(),
                r.getTransaksi().getGerai().getNama(),
                r.getTransaksi().getAnggotaId(),
                r.getTanggalRetur(),
                r.getStatus(),
                r.getMetodeRefund(),
                r.getTotalRefund(),
                r.getAlasan(),
                r.getDibuatOleh());
    }
}