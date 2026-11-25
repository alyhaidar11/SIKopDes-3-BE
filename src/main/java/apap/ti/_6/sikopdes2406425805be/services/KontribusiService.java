package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.kontribusi.KontribusiResponseDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.MetodeRefund;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.MetodePembayaran;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.StatusTransaksi;
import apap.ti._6.sikopdes2406425805be.repositories.ReturPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.repositories.TransaksiPenjualanRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class KontribusiService {

    private static final int MIN_YEAR = 2000;
    private static final int MAX_YEAR = 2100;

    private final TransaksiPenjualanRepository transaksiPenjualanRepository;
    private final ReturPenjualanRepository returPenjualanRepository;

    public KontribusiService(
            TransaksiPenjualanRepository transaksiPenjualanRepository,
            ReturPenjualanRepository returPenjualanRepository) {
        this.transaksiPenjualanRepository = transaksiPenjualanRepository;
        this.returPenjualanRepository = returPenjualanRepository;
    }

    @Transactional(readOnly = true)
    public List<KontribusiResponseDTO> hitungKontribusi(Integer tahun, List<String> anggotaIds) {
        if (tahun == null || tahun < MIN_YEAR || tahun > MAX_YEAR) {
            throw new BadRequestException(
                    "Tahun tidak valid: " + tahun + ". Gunakan tahun antara " + MIN_YEAR + " dan " + MAX_YEAR);
        }

        List<String> ids = anggotaIds == null ? List.of() : anggotaIds.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();

        if (ids.isEmpty()) {
            return List.of();
        }

        LocalDateTime start = LocalDate.of(tahun, 1, 1).atStartOfDay();
        LocalDateTime end = LocalDate.of(tahun + 1, 1, 1).atStartOfDay();

        Map<String, Long> belanjaTunai = toMap(transaksiPenjualanRepository.sumTotalPerAnggota(
                StatusTransaksi.SELESAI, MetodePembayaran.TUNAI, ids, start, end));
        Map<String, Long> returTunai = toMap(returPenjualanRepository.sumRefundPerAnggota(
                StatusRetur.SELESAI, MetodeRefund.TUNAI, ids, start, end));

        return ids.stream()
                .map(id -> new KontribusiResponseDTO(
                        id,
                        Math.max(0L, belanjaTunai.getOrDefault(id, 0L) - returTunai.getOrDefault(id, 0L))))
                .toList();
    }

    private Map<String, Long> toMap(List<Object[]> rows) {
        Map<String, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put((String) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }
}