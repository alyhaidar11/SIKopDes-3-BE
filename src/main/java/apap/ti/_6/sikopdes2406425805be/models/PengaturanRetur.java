package apap.ti._6.sikopdes2406425805be.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "pengaturan_retur")
public class PengaturanRetur {

    public static final Long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    @Column(name = "batas_hari_retur", nullable = false)
    private Integer batasHariRetur = 7;

    @Column(name = "batas_persetujuan", nullable = false)
    private Long batasPersetujuan = 500_000L;

    @Column(name = "diubah_oleh", length = 100)
    private String diubahOleh;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public PengaturanRetur() {
    }

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getBatasHariRetur() { return batasHariRetur; }
    public void setBatasHariRetur(Integer batasHariRetur) { this.batasHariRetur = batasHariRetur; }

    public Long getBatasPersetujuan() { return batasPersetujuan; }
    public void setBatasPersetujuan(Long batasPersetujuan) { this.batasPersetujuan = batasPersetujuan; }

    public String getDiubahOleh() { return diubahOleh; }
    public void setDiubahOleh(String diubahOleh) { this.diubahOleh = diubahOleh; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}