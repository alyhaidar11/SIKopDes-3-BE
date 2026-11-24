package apap.ti._6.sikopdes2406425805be.dto.retur;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ReturPenolakanRequestDTO {

    @NotBlank(message = "Alasan penolakan wajib diisi")
    @Size(max = 500, message = "Alasan penolakan maksimal 500 karakter")
    private String alasanPenolakan;

    public ReturPenolakanRequestDTO() {
    }

    public String getAlasanPenolakan() {
        return alasanPenolakan;
    }

    public void setAlasanPenolakan(String alasanPenolakan) {
        this.alasanPenolakan = alasanPenolakan;
    }
}