package apap.ti._6.sikopdes2406425805be.dto.statistik;

import java.util.List;

public class PenjualanStatistikResponseDTO {

    private long jumlahTransaksi;
    private long totalOmzet;
    private long omzetTunai;
    private long omzetTempo;
    private long totalUnitTerjual;
    private long totalNilaiRetur;
    private long totalUnitDiretur;
    private long omzetBersih;
    private ProdukTerlarisResponseDTO produkTerlaris;
    private List<ProdukTerlarisResponseDTO> limaProdukTerlaris;
    private List<OmzetPeriodeResponseDTO> omzetPeriode;

    public PenjualanStatistikResponseDTO() {
    }

    public PenjualanStatistikResponseDTO(
            long jumlahTransaksi,
            long totalOmzet,
            long omzetTunai,
            long omzetTempo,
            long totalUnitTerjual,
            long totalNilaiRetur,
            long totalUnitDiretur,
            long omzetBersih,
            ProdukTerlarisResponseDTO produkTerlaris,
            List<ProdukTerlarisResponseDTO> limaProdukTerlaris,
            List<OmzetPeriodeResponseDTO> omzetPeriode) {
        this.jumlahTransaksi = jumlahTransaksi;
        this.totalOmzet = totalOmzet;
        this.omzetTunai = omzetTunai;
        this.omzetTempo = omzetTempo;
        this.totalUnitTerjual = totalUnitTerjual;
        this.totalNilaiRetur = totalNilaiRetur;
        this.totalUnitDiretur = totalUnitDiretur;
        this.omzetBersih = omzetBersih;
        this.produkTerlaris = produkTerlaris;
        this.limaProdukTerlaris = limaProdukTerlaris;
        this.omzetPeriode = omzetPeriode;
    }

    public long getJumlahTransaksi() { return jumlahTransaksi; }
    public void setJumlahTransaksi(long jumlahTransaksi) { this.jumlahTransaksi = jumlahTransaksi; }

    public long getTotalOmzet() { return totalOmzet; }
    public void setTotalOmzet(long totalOmzet) { this.totalOmzet = totalOmzet; }

    public long getOmzetTunai() { return omzetTunai; }
    public void setOmzetTunai(long omzetTunai) { this.omzetTunai = omzetTunai; }

    public long getOmzetTempo() { return omzetTempo; }
    public void setOmzetTempo(long omzetTempo) { this.omzetTempo = omzetTempo; }

    public long getTotalUnitTerjual() { return totalUnitTerjual; }
    public void setTotalUnitTerjual(long totalUnitTerjual) { this.totalUnitTerjual = totalUnitTerjual; }

    public long getTotalNilaiRetur() { return totalNilaiRetur; }
    public void setTotalNilaiRetur(long totalNilaiRetur) { this.totalNilaiRetur = totalNilaiRetur; }

    public long getTotalUnitDiretur() { return totalUnitDiretur; }
    public void setTotalUnitDiretur(long totalUnitDiretur) { this.totalUnitDiretur = totalUnitDiretur; }

    public long getOmzetBersih() { return omzetBersih; }
    public void setOmzetBersih(long omzetBersih) { this.omzetBersih = omzetBersih; }

    public ProdukTerlarisResponseDTO getProdukTerlaris() { return produkTerlaris; }
    public void setProdukTerlaris(ProdukTerlarisResponseDTO produkTerlaris) { this.produkTerlaris = produkTerlaris; }

    public List<ProdukTerlarisResponseDTO> getLimaProdukTerlaris() { return limaProdukTerlaris; }
    public void setLimaProdukTerlaris(List<ProdukTerlarisResponseDTO> limaProdukTerlaris) { this.limaProdukTerlaris = limaProdukTerlaris; }

    public List<OmzetPeriodeResponseDTO> getOmzetPeriode() { return omzetPeriode; }
    public void setOmzetPeriode(List<OmzetPeriodeResponseDTO> omzetPeriode) { this.omzetPeriode = omzetPeriode; }
}