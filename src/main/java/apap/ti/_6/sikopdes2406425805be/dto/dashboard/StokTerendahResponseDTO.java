package apap.ti._6.sikopdes2406425805be.dto.dashboard;

import apap.ti._6.sikopdes2406425805be.models.StokGerai;

public record StokTerendahResponseDTO(
        String geraiId,
        String kodeGerai,
        String namaGerai,
        String produkId,
        String namaProduk,
        Integer jumlah) {

    public static StokTerendahResponseDTO fromEntity(StokGerai s) {
        return new StokTerendahResponseDTO(
                s.getGerai().getId(),
                s.getGerai().getKodeGerai(),
                s.getGerai().getNama(),
                s.getProduk().getId(),
                s.getProduk().getNama(),
                s.getJumlah());
    }
}