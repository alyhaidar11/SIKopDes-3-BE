package apap.ti._6.sikopdes2406425805be.dto.produk;

import apap.ti._6.sikopdes2406425805be.models.Produk;

public record ProdukInternalResponseDTO(
        String id,
        String kodeProduk,
        String nama,
        boolean statusAktif) {

    public static ProdukInternalResponseDTO fromEntity(Produk produk) {
        return new ProdukInternalResponseDTO(
                produk.getId(),
                produk.getKodeProduk(),
                produk.getNama(),
                Boolean.TRUE.equals(produk.getStatusAktif()));
    }
}