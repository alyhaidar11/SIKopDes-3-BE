package apap.ti._6.sikopdes2406425805be.dto.penjualan;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ReturTersediaResponseDTO(
        String transaksiId,
        String status,
        LocalDateTime tanggalTransaksi,
        Integer batasHariRetur,
        LocalDate batasTanggalRetur,
        boolean dapatDiretur,
        String pesan,
        List<ItemReturTersedia> items) {

    public record ItemReturTersedia(
            String detailTransaksiId,
            String produkId,
            String namaProduk,
            Long hargaSatuan,
            Integer jumlahDibeli,
            Long jumlahDiretur,
            Long jumlahMenunggu,
            Long sisaDapatDiretur) {
    }
}