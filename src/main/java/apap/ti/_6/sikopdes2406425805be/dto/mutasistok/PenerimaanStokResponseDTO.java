package apap.ti._6.sikopdes2406425805be.dto.mutasistok;

import java.time.LocalDateTime;

import apap.ti._6.sikopdes2406425805be.models.MutasiStok;
import apap.ti._6.sikopdes2406425805be.models.MutasiStok.JenisMutasi;
import apap.ti._6.sikopdes2406425805be.models.MutasiStok.SumberMutasi;

public record PenerimaanStokResponseDTO(
        String id,
        String geraiId,
        String produkId,
        JenisMutasi jenis,
        Integer jumlah,
        Integer stokSebelum,
        Integer stokSesudah,
        SumberMutasi sumber,
        String referensiId,
        String keterangan,
        String dicatatOleh,
        LocalDateTime tanggalMutasi) {

    public static PenerimaanStokResponseDTO fromEntity(MutasiStok m) {
        return new PenerimaanStokResponseDTO(
                m.getId(),
                m.getGerai().getId(),
                m.getProduk().getId(),
                m.getJenis(),
                m.getJumlah(),
                m.getStokSebelum(),
                m.getStokSesudah(),
                m.getSumber(),
                m.getReferensiId(),
                m.getKeterangan(),
                m.getDicatatOleh(),
                m.getTanggalMutasi());
    }
}