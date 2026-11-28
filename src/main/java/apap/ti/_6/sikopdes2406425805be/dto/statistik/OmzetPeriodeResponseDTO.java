package apap.ti._6.sikopdes2406425805be.dto.statistik;

public class OmzetPeriodeResponseDTO {

    private String periode;
    private int nomorPeriode;
    private long totalOmzet;
    private long nilaiRetur;
    private long omzetBersih;
    private long omzetTunai;
    private long omzetTempo;

    public OmzetPeriodeResponseDTO() {
    }

    public OmzetPeriodeResponseDTO(String periode, int nomorPeriode, long totalOmzet) {
        this(periode, nomorPeriode, totalOmzet, 0L, totalOmzet);
    }

    public OmzetPeriodeResponseDTO(String periode, int nomorPeriode,
            long omzetTunai, long omzetTempo, long nilaiRetur) {
        this.periode = periode;
        this.nomorPeriode = nomorPeriode;
        this.omzetTunai = omzetTunai;
        this.omzetTempo = omzetTempo;
        this.totalOmzet = omzetTunai + omzetTempo;
        this.nilaiRetur = nilaiRetur;
        this.omzetBersih = this.totalOmzet - nilaiRetur;
    }

    public String getPeriode() { return periode; }
    public void setPeriode(String periode) { this.periode = periode; }

    public int getNomorPeriode() { return nomorPeriode; }
    public void setNomorPeriode(int nomorPeriode) { this.nomorPeriode = nomorPeriode; }

    public long getTotalOmzet() { return totalOmzet; }
    public void setTotalOmzet(long totalOmzet) { this.totalOmzet = totalOmzet; }

    public long getNilaiRetur() { return nilaiRetur; }
    public void setNilaiRetur(long nilaiRetur) { this.nilaiRetur = nilaiRetur; }

    public long getOmzetBersih() { return omzetBersih; }
    public void setOmzetBersih(long omzetBersih) { this.omzetBersih = omzetBersih; }

    public long getOmzetTunai() { return omzetTunai; }
    public void setOmzetTunai(long omzetTunai) { this.omzetTunai = omzetTunai; }

    public long getOmzetTempo() { return omzetTempo; }
    public void setOmzetTempo(long omzetTempo) { this.omzetTempo = omzetTempo; }
}