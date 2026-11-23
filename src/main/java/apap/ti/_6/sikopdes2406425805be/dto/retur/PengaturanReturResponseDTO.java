package apap.ti._6.sikopdes2406425805be.dto.retur;

import apap.ti._6.sikopdes2406425805be.models.PengaturanRetur;

import java.time.LocalDateTime;

public class PengaturanReturResponseDTO {

    private Integer batasHariRetur;
    private Long batasPersetujuan;
    private String diubahOleh;
    private LocalDateTime updatedAt;

    public PengaturanReturResponseDTO() {
    }

    public PengaturanReturResponseDTO(
            Integer batasHariRetur,
            Long batasPersetujuan,
            String diubahOleh,
            LocalDateTime updatedAt) {
        this.batasHariRetur = batasHariRetur;
        this.batasPersetujuan = batasPersetujuan;
        this.diubahOleh = diubahOleh;
        this.updatedAt = updatedAt;
    }

    public static PengaturanReturResponseDTO fromEntity(PengaturanRetur p) {
        return new PengaturanReturResponseDTO(
                p.getBatasHariRetur(),
                p.getBatasPersetujuan(),
                p.getDiubahOleh(),
                p.getUpdatedAt());
    }

    public Integer getBatasHariRetur() { return batasHariRetur; }
    public void setBatasHariRetur(Integer batasHariRetur) { this.batasHariRetur = batasHariRetur; }

    public Long getBatasPersetujuan() { return batasPersetujuan; }
    public void setBatasPersetujuan(Long batasPersetujuan) { this.batasPersetujuan = batasPersetujuan; }

    public String getDiubahOleh() { return diubahOleh; }
    public void setDiubahOleh(String diubahOleh) { this.diubahOleh = diubahOleh; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}