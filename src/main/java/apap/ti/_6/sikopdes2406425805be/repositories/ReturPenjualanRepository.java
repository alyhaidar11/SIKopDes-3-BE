package apap.ti._6.sikopdes2406425805be.repositories;

import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;

@Repository
public interface ReturPenjualanRepository
        extends JpaRepository<ReturPenjualan, String>, JpaSpecificationExecutor<ReturPenjualan> {

    List<ReturPenjualan> findByTransaksiIdOrderByTanggalReturDesc(String transaksiId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ReturPenjualan> findWithLockById(String id);

    boolean existsByTransaksiIdAndStatusIn(String transaksiId, Collection<StatusRetur> statuses);

    long countByStatus(StatusRetur status);

    @Query("select max(r.id) from ReturPenjualan r")
    Optional<String> findMaxId();

    @Query("""
            select count(r), coalesce(sum(r.totalRefund), 0)
            from ReturPenjualan r
            where r.status = :status
              and r.tanggalRetur >= :start and r.tanggalRetur < :end
            """)
    List<Object[]> countAndSumByStatusBetween(
            @Param("status") StatusRetur status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("""
        select coalesce(sum(r.totalRefund), 0L) from ReturPenjualan r
        where r.status = :status
          and r.tanggalRetur >= :start
          and r.tanggalRetur < :end
          and (cast(:geraiId as string) is null or r.transaksi.gerai.id = :geraiId)
        """)
    long sumTotalRefundByPeriode(
            @Param("status") StatusRetur status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            @Param("geraiId") String geraiId);

    @Query("""
            select month(r.tanggalRetur), coalesce(sum(r.totalRefund), 0L)
            from ReturPenjualan r
            where r.status = :status
            and r.tanggalRetur >= :start
            and r.tanggalRetur < :end
            and (cast(:geraiId as string) is null or r.transaksi.gerai.id = :geraiId)
            group by month(r.tanggalRetur)
            """)
    List<Object[]> sumTotalRefundPerBulan(
            @Param("status") StatusRetur status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            @Param("geraiId") String geraiId);

    @Override
    @EntityGraph(attributePaths = {"transaksi", "transaksi.gerai"})
    List<ReturPenjualan> findAll(Specification<ReturPenjualan> spec, Sort sort);

    @EntityGraph(attributePaths = {
            "transaksi", "transaksi.gerai",
            "details", "details.detailTransaksi", "details.detailTransaksi.produk"})
    @Query("select r from ReturPenjualan r where r.id = :id")
    Optional<ReturPenjualan> findDetailById(@Param("id") String id);

        @Query("""
        select t.anggotaId, coalesce(sum(r.totalRefund), 0L)
        from ReturPenjualan r
        join r.transaksi t
        where r.status = :status
          and r.metodeRefund = :metode
          and t.anggotaId in :anggotaIds
          and t.tanggalTransaksi >= :start
          and t.tanggalTransaksi < :end
        group by t.anggotaId
        """)
    List<Object[]> sumRefundPerAnggota(
            @Param("status") ReturPenjualan.StatusRetur status,
            @Param("metode") ReturPenjualan.MetodeRefund metode,
            @Param("anggotaIds") java.util.Collection<String> anggotaIds,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("""
            select count(r), coalesce(sum(r.totalRefund), 0L)
            from ReturPenjualan r
            where r.status = :status
            and r.tanggalRetur >= :start and r.tanggalRetur < :end
            and (cast(:geraiId as string) is null or r.transaksi.gerai.id = :geraiId)
            """)
    List<Object[]> countAndSumByPeriode(
            @Param("status") StatusRetur status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            @Param("geraiId") String geraiId);

    @Query("""
            select count(r) from ReturPenjualan r
            where r.status = :status
            and (cast(:geraiId as string) is null or r.transaksi.gerai.id = :geraiId)
            """)
    long countByStatusAndGerai(
            @Param("status") StatusRetur status,
            @Param("geraiId") String geraiId);
}