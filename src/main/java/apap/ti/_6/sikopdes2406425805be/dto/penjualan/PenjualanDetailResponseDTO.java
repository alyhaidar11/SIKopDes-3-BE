package apap.ti._6.sikopdes2406425805be.dto.penjualan;

import java.time.LocalDateTime;
import java.util.List;

import apap.ti._6.sikopdes2406425805be.dto.anggota.AnggotaRefDTO;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.MetodePembayaran;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.StatusTransaksi;

public class PenjualanDetailResponseDTO {

    private final String id;
    private final LocalDateTime tanggalTransaksi;
    private final StatusTransaksi status;
    private final String kodeGerai;
    private final String namaGerai;
    private final String anggotaId;
    private final String namaAnggota;
    private final String nomorAnggota;
    private final MetodePembayaran metodePembayaran;
    private final String klaimId;
    private final String kasirId;
    private final String namaKasir;
    private final Long total;
    private final LocalDateTime tanggalPembatalan;
    private final String alasanPembatalan;
    private final List<DetailTransaksiResponseDTO> detailTransaksi;
    private final List<ReturRingkasResponseDTO> daftarRetur;

    private PenjualanDetailResponseDTO(
            TransaksiPenjualan t,
            AnggotaRefDTO anggota,
            List<DetailTransaksiResponseDTO> detailTransaksi,
            List<ReturRingkasResponseDTO> daftarRetur) {
        this.id = t.getId();
        this.tanggalTransaksi = t.getTanggalTransaksi();
        this.status = t.getStatus();
        this.kodeGerai = t.getGerai().getKodeGerai();
        this.namaGerai = t.getGerai().getNama();
        this.anggotaId = t.getAnggotaId();
        this.namaAnggota = anggota != null ? anggota.getNama() : null;
        this.nomorAnggota = anggota != null ? anggota.getNomorAnggota() : null;
        this.metodePembayaran = t.getMetodePembayaran();
        this.klaimId = t.getKlaimId();
        this.kasirId = t.getKasirId();
        this.namaKasir = t.getNamaKasir();
        this.total = t.getTotal();
        this.tanggalPembatalan = t.getTanggalPembatalan();
        this.alasanPembatalan = t.getAlasanPembatalan();
        this.detailTransaksi = detailTransaksi;
        this.daftarRetur = daftarRetur;
    }

    public static PenjualanDetailResponseDTO fromEntity(
            TransaksiPenjualan transaksi,
            AnggotaRefDTO anggota,
            List<DetailTransaksiResponseDTO> detailTransaksi,
            List<ReturRingkasResponseDTO> daftarRetur) {
        return new PenjualanDetailResponseDTO(transaksi, anggota, detailTransaksi, daftarRetur);
    }

    public String getId() { return id; }
    public LocalDateTime getTanggalTransaksi() { return tanggalTransaksi; }
    public StatusTransaksi getStatus() { return status; }
    public String getKodeGerai() { return kodeGerai; }
    public String getNamaGerai() { return namaGerai; }
    public String getAnggotaId() { return anggotaId; }
    public String getNamaAnggota() { return namaAnggota; }
    public String getNomorAnggota() { return nomorAnggota; }
    public MetodePembayaran getMetodePembayaran() { return metodePembayaran; }
    public String getKlaimId() { return klaimId; }
    public String getKasirId() { return kasirId; }
    public String getNamaKasir() { return namaKasir; }
    public Long getTotal() { return total; }
    public LocalDateTime getTanggalPembatalan() { return tanggalPembatalan; }
    public String getAlasanPembatalan() { return alasanPembatalan; }
    public List<DetailTransaksiResponseDTO> getDetailTransaksi() { return detailTransaksi; }
    public List<ReturRingkasResponseDTO> getDaftarRetur() { return daftarRetur; }
}