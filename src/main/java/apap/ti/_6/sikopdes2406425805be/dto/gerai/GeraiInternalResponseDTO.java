package apap.ti._6.sikopdes2406425805be.dto.gerai;

import apap.ti._6.sikopdes2406425805be.models.Gerai;

public record GeraiInternalResponseDTO(
        String id,
        String kodeGerai,
        String nama,
        String alamat,
        Double latitude,
        Double longitude,
        boolean statusAktif) {

    public static GeraiInternalResponseDTO fromEntity(Gerai gerai) {
        return new GeraiInternalResponseDTO(
                gerai.getId(),
                gerai.getKodeGerai(),
                gerai.getNama(),
                gerai.getAlamat(),
                gerai.getLatitude(),
                gerai.getLongitude(),
                Boolean.TRUE.equals(gerai.getStatusAktif()));
    }
}