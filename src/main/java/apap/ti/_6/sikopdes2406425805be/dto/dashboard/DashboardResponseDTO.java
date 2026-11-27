package apap.ti._6.sikopdes2406425805be.dto.dashboard;

import java.util.List;

public record DashboardResponseDTO(
        long jumlahGeraiAktif,
        long jumlahProdukAktif,
        long jumlahTransaksiSelesai,
        long totalOmzet,
        long omzetTunai,
        long omzetTempo,
        long jumlahRetur,
        long totalNilaiRetur,
        long jumlahReturMenunggu,
        List<StokTerendahResponseDTO> stokTerendah) {
}