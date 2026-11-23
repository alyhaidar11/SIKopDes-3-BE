package apap.ti._6.sikopdes2406425805be.dto.retur;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class PengaturanReturUpdateRequestDTO {

    @NotNull(message = "Batas hari retur wajib diisi")
    @Min(value = 1, message = "Batas hari retur minimal 1")
    @Max(value = 30, message = "Batas hari retur maksimal 30")
    private Integer batasHariRetur;

    @NotNull(message = "Batas persetujuan wajib diisi")
    @Min(value = 0, message = "Batas persetujuan tidak boleh negatif")
    private Long batasPersetujuan;

    public PengaturanReturUpdateRequestDTO() {
    }

    public PengaturanReturUpdateRequestDTO(Integer batasHariRetur, Long batasPersetujuan) {
        this.batasHariRetur = batasHariRetur;
        this.batasPersetujuan = batasPersetujuan;
    }

    public Integer getBatasHariRetur() { return batasHariRetur; }
    public void setBatasHariRetur(Integer batasHariRetur) { this.batasHariRetur = batasHariRetur; }

    public Long getBatasPersetujuan() { return batasPersetujuan; }
    public void setBatasPersetujuan(Long batasPersetujuan) { this.batasPersetujuan = batasPersetujuan; }
}