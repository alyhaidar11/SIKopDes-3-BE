package apap.ti._6.sikopdes2406425805be.dto.retur;

import apap.ti._6.sikopdes2406425805be.models.DetailRetur;
import apap.ti._6.sikopdes2406425805be.models.DetailRetur.KondisiBarang;
import apap.ti._6.sikopdes2406425805be.models.DetailTransaksi;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.MetodeRefund;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.MetodePembayaran;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.StatusTransaksi;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public record ReturDetailResponseDTO(
        String id,
        LocalDateTime tanggalRetur,
        String alasan,
        StatusRetur status,
        MetodeRefund metodeRefund,
        Long totalRefund,
        String dibuatOleh,
        String diputuskanOleh,
        LocalDateTime tanggalKeputusan,
        String alasanPenolakan,
        String koreksiKlaimId,
        TransaksiAsal transaksi,
        List<ItemRetur> items) {

    public record TransaksiAsal(
            String id,
            LocalDateTime tanggalTransaksi,
            StatusTransaksi status,
            MetodePembayaran metodePembayaran,
            String klaimId,
            Long total,
            String geraiId,
            String kodeGerai,
            String namaGerai,
            String anggotaId,
            String namaKasir) {
    }

    public record ItemRetur(
            String detailTransaksiId,
            String produkId,
            String namaProduk,
            Integer jumlahDibeli,
            Long hargaSatuan,
            Integer jumlahDiretur,
            KondisiBarang kondisi,
            Long nilaiRefund) {
    }

    // Panggil di dalam transaksi atau dengan entity graph (relasi bersifat LAZY).
    public static ReturDetailResponseDTO fromEntity(ReturPenjualan r) {
        TransaksiPenjualan t = r.getTransaksi();

        TransaksiAsal asal = new TransaksiAsal(
                t.getId(),
                t.getTanggalTransaksi(),
                t.getStatus(),
                t.getMetodePembayaran(),
                t.getKlaimId(),
                t.getTotal(),
                t.getGerai().getId(),
                t.getGerai().getKodeGerai(),
                t.getGerai().getNama(),
                t.getAnggotaId(),
                t.getNamaKasir());

        List<ItemRetur> items = r.getDetails().stream()
                .map(ReturDetailResponseDTO::toItem)
                .sorted(Comparator.comparing(ItemRetur::namaProduk, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(ItemRetur::detailTransaksiId))
                .toList();

        return new ReturDetailResponseDTO(
                r.getId(),
                r.getTanggalRetur(),
                r.getAlasan(),
                r.getStatus(),
                r.getMetodeRefund(),
                r.getTotalRefund(),
                r.getDibuatOleh(),
                r.getDiputuskanOleh(),
                r.getTanggalKeputusan(),
                r.getAlasanPenolakan(),
                r.getKoreksiKlaimId(),
                asal,
                items);
    }

    private static ItemRetur toItem(DetailRetur d) {
        DetailTransaksi dt = d.getDetailTransaksi();
        return new ItemRetur(
                dt.getId(),
                dt.getProduk().getId(),
                dt.getNamaProduk(),
                dt.getJumlah(),
                dt.getHargaSatuan(),
                d.getJumlah(),
                d.getKondisi(),
                d.getNilaiRefund());
    }
}