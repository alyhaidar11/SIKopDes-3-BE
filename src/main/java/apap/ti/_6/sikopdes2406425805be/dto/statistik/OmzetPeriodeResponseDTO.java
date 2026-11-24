package apap.ti._6.sikopdes2406425805be.dto.statistik;

public class OmzetPeriodeResponseDTO {

    private String periode;
    private int nomorPeriode;
    private long totalOmzet;
    private long nilaiRetur;
    private long omzetBersih;

    public OmzetPeriodeResponseDTO() {
    }

    public OmzetPeriodeResponseDTO(String periode, int nomorPeriode, long totalOmzet) {
        this(periode, nomorPeriode, totalOmzet, 0L, totalOmzet);
    }

    public OmzetPeriodeResponseDTO(
            String periode,
            int nomorPeriode,
            long totalOmzet,
            long nilaiRetur,
            long omzetBersih) {
        this.periode = periode;
        this.nomorPeriode = nomorPeriode;
        this.totalOmzet = totalOmzet;
        this.nilaiRetur = nilaiRetur;
        this.omzetBersih = omzetBersih;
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
}