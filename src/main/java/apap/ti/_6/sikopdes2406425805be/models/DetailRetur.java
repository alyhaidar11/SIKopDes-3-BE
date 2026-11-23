package apap.ti._6.sikopdes2406425805be.models;

import jakarta.persistence.*;

@Entity
@Table(name = "detail_retur")
public class DetailRetur {

    public enum KondisiBarang {
        BAIK, RUSAK
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "retur_id", nullable = false)
    private ReturPenjualan retur;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "detail_transaksi_id", nullable = false)
    private DetailTransaksi detailTransaksi;

    @Column(nullable = false)
    private Integer jumlah;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private KondisiBarang kondisi;

    @Column(name = "nilai_refund", nullable = false)
    private Long nilaiRefund;

    public DetailRetur() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ReturPenjualan getRetur() { return retur; }
    public void setRetur(ReturPenjualan retur) { this.retur = retur; }

    public DetailTransaksi getDetailTransaksi() { return detailTransaksi; }
    public void setDetailTransaksi(DetailTransaksi detailTransaksi) { this.detailTransaksi = detailTransaksi; }

    public Integer getJumlah() { return jumlah; }
    public void setJumlah(Integer jumlah) { this.jumlah = jumlah; }

    public KondisiBarang getKondisi() { return kondisi; }
    public void setKondisi(KondisiBarang kondisi) { this.kondisi = kondisi; }

    public Long getNilaiRefund() { return nilaiRefund; }
    public void setNilaiRefund(Long nilaiRefund) { this.nilaiRefund = nilaiRefund; }
}