package apap.ti._6.sikopdes2406425805be.dto.anggota;

public record AnggotaResponseDTO(
        String id,
        String nomorAnggota,
        String nama,
        String email,
        String telepon,
        String statusKeanggotaan,
        boolean aktif) {
}