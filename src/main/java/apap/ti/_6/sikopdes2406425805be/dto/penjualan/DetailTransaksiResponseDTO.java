package apap.ti._6.sikopdes2406425805be.dto.penjualan;

import apap.ti._6.sikopdes2406425805be.models.DetailTransaksi;
import apap.ti._6.sikopdes2406425805be.models.DetailTransaksi.JenisHarga;

public class DetailTransaksiResponseDTO {

    private String detailTransaksiId;
    private String produkId;
    private String namaProduk;
    private Integer jumlah;
    private JenisHarga jenisHarga;
    private Long hargaSatuan;
    private Long subtotal;
    private Long jumlahDiretur;

    public DetailTransaksiResponseDTO() {
    }

    public DetailTransaksiResponseDTO(
            String detailTransaksiId,
            String produkId,
            String namaProduk,
            Integer jumlah,
            JenisHarga jenisHarga,
            Long hargaSatuan,
            Long subtotal,
            Long jumlahDiretur) {
        this.detailTransaksiId = detailTransaksiId;
        this.produkId = produkId;
        this.namaProduk = namaProduk;
        this.jumlah = jumlah;
        this.jenisHarga = jenisHarga;
        this.hargaSatuan = hargaSatuan;
        this.subtotal = subtotal;
        this.jumlahDiretur = jumlahDiretur;
    }

    public static DetailTransaksiResponseDTO fromEntity(DetailTransaksi detail) {
        return fromEntity(detail, 0L);
    }

    public static DetailTransaksiResponseDTO fromEntity(DetailTransaksi detail, long jumlahDiretur) {
        return new DetailTransaksiResponseDTO(
                detail.getId(),
                detail.getProduk().getId(),
                detail.getNamaProduk(),
                detail.getJumlah(),
                detail.getJenisHarga(),
                detail.getHargaSatuan(),
                detail.getSubtotal(),
                jumlahDiretur);
    }

    public String getDetailTransaksiId() { return detailTransaksiId; }
    public void setDetailTransaksiId(String detailTransaksiId) { this.detailTransaksiId = detailTransaksiId; }

    public String getProdukId() { return produkId; }
    public void setProdukId(String produkId) { this.produkId = produkId; }

    public String getNamaProduk() { return namaProduk; }
    public void setNamaProduk(String namaProduk) { this.namaProduk = namaProduk; }

    public Integer getJumlah() { return jumlah; }
    public void setJumlah(Integer jumlah) { this.jumlah = jumlah; }

    public JenisHarga getJenisHarga() { return jenisHarga; }
    public void setJenisHarga(JenisHarga jenisHarga) { this.jenisHarga = jenisHarga; }

    public Long getHargaSatuan() { return hargaSatuan; }
    public void setHargaSatuan(Long hargaSatuan) { this.hargaSatuan = hargaSatuan; }

    public Long getSubtotal() { return subtotal; }
    public void setSubtotal(Long subtotal) { this.subtotal = subtotal; }

    public Long getJumlahDiretur() { return jumlahDiretur; }
    public void setJumlahDiretur(Long jumlahDiretur) { this.jumlahDiretur = jumlahDiretur; }
}