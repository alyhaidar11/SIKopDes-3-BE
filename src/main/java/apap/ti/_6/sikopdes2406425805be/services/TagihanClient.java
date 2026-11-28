package apap.ti._6.sikopdes2406425805be.services;

import java.time.LocalDateTime;

public interface TagihanClient {

    String buatKlaim(
            String anggotaId,
            long nominal,
            LocalDateTime tanggalTransaksi,
            String kategori,
            String keterangan,
            String referensiId);

    HasilKoreksi koreksiKlaim(String klaimId, long nominal, String referensiId);

    void batalkanKoreksi(String koreksiId, String alasan);

    void batalkanKlaim(String klaimId, String alasan);

    record HasilKoreksi(String koreksiId, boolean klaimLunas) { }
}
