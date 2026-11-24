package apap.ti._6.sikopdes2406425805be.dto.anggota;

public class AnggotaRefDTO {

    private String id;
    private String nomorAnggota;
    private String nama;
    private String statusKeanggotaan;

    public AnggotaRefDTO() {
    }

    public AnggotaRefDTO(String id, String nomorAnggota, String nama, String statusKeanggotaan) {
        this.id = id;
        this.nomorAnggota = nomorAnggota;
        this.nama = nama;
        this.statusKeanggotaan = statusKeanggotaan;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNomorAnggota() { return nomorAnggota; }
    public void setNomorAnggota(String nomorAnggota) { this.nomorAnggota = nomorAnggota; }

    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }

    public String getStatusKeanggotaan() { return statusKeanggotaan; }
    public void setStatusKeanggotaan(String statusKeanggotaan) { this.statusKeanggotaan = statusKeanggotaan; }
}