package apap.ti._6.sikopdes2406425805be.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "retur_penjualan")
public class ReturPenjualan {

    public enum StatusRetur {
        MENUNGGU_PERSETUJUAN, SELESAI, DITOLAK
    }

    public enum MetodeRefund {
        TUNAI, KOREKSI_KLAIM
    }

    @Id
    @Column(length = 20)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaksi_id", nullable = false)
    private TransaksiPenjualan transaksi;

    @Column(name = "tanggal_retur", nullable = false)
    private LocalDateTime tanggalRetur;

    @Column(nullable = false, length = 500)
    private String alasan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusRetur status;

    @Enumerated(EnumType.STRING)
    @Column(name = "metode_refund", length = 30)
    private MetodeRefund metodeRefund;

    @Column(name = "total_refund", nullable = false)
    private Long totalRefund = 0L;

    @Column(name = "dibuat_oleh", length = 100)
    private String dibuatOleh;

    @Column(name = "diputuskan_oleh", length = 100)
    private String diputuskanOleh;

    @Column(name = "tanggal_keputusan")
    private LocalDateTime tanggalKeputusan;

    @Column(name = "alasan_penolakan", length = 500)
    private String alasanPenolakan;

    @Column(name = "koreksi_klaim_id", length = 50)
    private String koreksiKlaimId;

    @OneToMany(mappedBy = "retur", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetailRetur> details = new ArrayList<>();

    public ReturPenjualan() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.tanggalRetur == null) {
            this.tanggalRetur = LocalDateTime.now();
        }
    }

    public void addDetail(DetailRetur detail) {
        detail.setRetur(this);
        this.details.add(detail);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public TransaksiPenjualan getTransaksi() { return transaksi; }
    public void setTransaksi(TransaksiPenjualan transaksi) { this.transaksi = transaksi; }

    public LocalDateTime getTanggalRetur() { return tanggalRetur; }
    public void setTanggalRetur(LocalDateTime tanggalRetur) { this.tanggalRetur = tanggalRetur; }

    public String getAlasan() { return alasan; }
    public void setAlasan(String alasan) { this.alasan = alasan; }

    public StatusRetur getStatus() { return status; }
    public void setStatus(StatusRetur status) { this.status = status; }

    public MetodeRefund getMetodeRefund() { return metodeRefund; }
    public void setMetodeRefund(MetodeRefund metodeRefund) { this.metodeRefund = metodeRefund; }

    public Long getTotalRefund() { return totalRefund; }
    public void setTotalRefund(Long totalRefund) { this.totalRefund = totalRefund; }

    public String getDibuatOleh() { return dibuatOleh; }
    public void setDibuatOleh(String dibuatOleh) { this.dibuatOleh = dibuatOleh; }

    public String getDiputuskanOleh() { return diputuskanOleh; }
    public void setDiputuskanOleh(String diputuskanOleh) { this.diputuskanOleh = diputuskanOleh; }

    public LocalDateTime getTanggalKeputusan() { return tanggalKeputusan; }
    public void setTanggalKeputusan(LocalDateTime tanggalKeputusan) { this.tanggalKeputusan = tanggalKeputusan; }

    public String getAlasanPenolakan() { return alasanPenolakan; }
    public void setAlasanPenolakan(String alasanPenolakan) { this.alasanPenolakan = alasanPenolakan; }

    public String getKoreksiKlaimId() { return koreksiKlaimId; }
    public void setKoreksiKlaimId(String koreksiKlaimId) { this.koreksiKlaimId = koreksiKlaimId; }

    public List<DetailRetur> getDetails() { return details; }
    public void setDetails(List<DetailRetur> details) { this.details = details; }
}