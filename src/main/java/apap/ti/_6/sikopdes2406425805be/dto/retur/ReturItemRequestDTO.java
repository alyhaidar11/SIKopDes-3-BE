package apap.ti._6.sikopdes2406425805be.dto.retur;

import apap.ti._6.sikopdes2406425805be.models.DetailRetur.KondisiBarang;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ReturItemRequestDTO {

    @NotBlank(message = "detailTransaksiId wajib diisi")
    private String detailTransaksiId;

    @NotNull(message = "Jumlah retur wajib diisi")
    @Min(value = 1, message = "Jumlah retur harus lebih dari 0")
    private Integer jumlah;

    @NotNull(message = "Kondisi barang wajib diisi (BAIK atau RUSAK)")
    private KondisiBarang kondisi;

    public ReturItemRequestDTO() {}

    public String getDetailTransaksiId() { return detailTransaksiId; }
    public void setDetailTransaksiId(String v) { this.detailTransaksiId = v; }
    public Integer getJumlah() { return jumlah; }
    public void setJumlah(Integer v) { this.jumlah = v; }
    public KondisiBarang getKondisi() { return kondisi; }
    public void setKondisi(KondisiBarang v) { this.kondisi = v; }
}