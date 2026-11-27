package apap.ti._6.sikopdes2406425805be.dto.retur;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ReturCreateRequestDTO {

    @NotBlank(message = "transaksiId wajib diisi")
    private String transaksiId;

    @NotBlank(message = "Alasan retur wajib diisi")
    @Size(max = 500, message = "Alasan retur maksimal 500 karakter")
    private String alasan;

    @NotEmpty(message = "Minimal satu item retur harus dipilih")
    @Valid
    private List<ReturItemRequestDTO> items;

    public ReturCreateRequestDTO() {}

    public String getTransaksiId() { return transaksiId; }
    public void setTransaksiId(String v) { this.transaksiId = v; }
    public String getAlasan() { return alasan; }
    public void setAlasan(String v) { this.alasan = v; }
    public List<ReturItemRequestDTO> getItems() { return items; }
    public void setItems(List<ReturItemRequestDTO> v) { this.items = v; }
}