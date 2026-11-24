package apap.ti._6.sikopdes2406425805be.repositories;

import apap.ti._6.sikopdes2406425805be.models.DetailRetur;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;

import java.util.Collection;
import java.util.List;

@Repository
public interface DetailReturRepository extends JpaRepository<DetailRetur, Long> {

    @Query("""
            select coalesce(sum(d.jumlah), 0)
            from DetailRetur d
            where d.detailTransaksi.id = :detailTransaksiId
              and d.retur.status in :statuses
            """)
    long sumJumlahByDetailTransaksi(
            @Param("detailTransaksiId") String detailTransaksiId,
            @Param("statuses") Collection<StatusRetur> statuses);

    @Query("""
            select d.detailTransaksi.id, sum(d.jumlah)
            from DetailRetur d
            where d.retur.transaksi.id = :transaksiId
              and d.retur.status in :statuses
            group by d.detailTransaksi.id
            """)
    List<Object[]> sumJumlahPerDetailByTransaksi(
            @Param("transaksiId") String transaksiId,
            @Param("statuses") Collection<StatusRetur> statuses);

    @Query("""
        select coalesce(sum(d.jumlah), 0L) from DetailRetur d
        where d.retur.status = :status
          and d.retur.tanggalRetur >= :start
          and d.retur.tanggalRetur < :end
          and (cast(:geraiId as string) is null or d.retur.transaksi.gerai.id = :geraiId)
        """)
    long sumJumlahByPeriode(
            @Param("status") StatusRetur status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            @Param("geraiId") String geraiId);
}