package apap.ti._6.sikopdes2406425805be.dto.retur;

public record LaporanReturProdukResponseDTO(
        String produkId,
        String namaProduk,
        long unitDiretur,
        long unitBaik,
        long unitRusak,
        long nilaiRefund,
        long unitTerjual,
        double persentaseRetur) {
}