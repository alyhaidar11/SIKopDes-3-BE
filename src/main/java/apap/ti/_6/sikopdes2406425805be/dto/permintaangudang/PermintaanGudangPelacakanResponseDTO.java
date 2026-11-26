package apap.ti._6.sikopdes2406425805be.dto.permintaangudang;

public record PermintaanGudangPelacakanResponseDTO(
        String nomor,
        String statusPermintaan,
        String statusPengiriman,
        String nomorTrip,
        String namaKurir,
        Integer urutanDalamTrip,
        Integer jumlahGeraiDalamTrip,
        String estimasiTiba) {
}