package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.retur.LaporanReturProdukResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturPenolakanRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturResponseDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.exceptions.InvalidReturStatusException;
import apap.ti._6.sikopdes2406425805be.exceptions.ResourceNotFoundException;
import apap.ti._6.sikopdes2406425805be.models.DetailRetur.KondisiBarang;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.StatusTransaksi;
import apap.ti._6.sikopdes2406425805be.repositories.DetailReturRepository;
import apap.ti._6.sikopdes2406425805be.repositories.DetailTransaksiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.ReturPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReturService {

    private static final LocalDate DEFAULT_START = LocalDate.of(2000, 1, 1);
    private static final LocalDate DEFAULT_END = LocalDate.of(2100, 12, 31);

    private final ReturPenjualanRepository returPenjualanRepository;
    private final DetailReturRepository detailReturRepository;
    private final DetailTransaksiRepository detailTransaksiRepository;
    private final GeraiService geraiService;

    public ReturService(
            ReturPenjualanRepository returPenjualanRepository,
            DetailReturRepository detailReturRepository,
            DetailTransaksiRepository detailTransaksiRepository,
            GeraiService geraiService) {
        this.returPenjualanRepository = returPenjualanRepository;
        this.detailReturRepository = detailReturRepository;
        this.detailTransaksiRepository = detailTransaksiRepository;
        this.geraiService = geraiService;
    }

    @Transactional
    public ReturResponseDTO tolak(String id, ReturPenolakanRequestDTO request, AuthUser user) {
        ReturPenjualan retur = returPenjualanRepository.findWithLockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Retur", id));

        if (retur.getStatus() != StatusRetur.MENUNGGU_PERSETUJUAN) {
            throw new InvalidReturStatusException(retur.getId(), retur.getStatus());
        }

        String alasan = request.getAlasanPenolakan() == null ? "" : request.getAlasanPenolakan().trim();
        if (alasan.isEmpty()) {
            throw new BadRequestException("Alasan penolakan wajib diisi");
        }

        retur.setStatus(StatusRetur.DITOLAK);
        retur.setAlasanPenolakan(alasan);
        retur.setDiputuskanOleh(user.nama());
        retur.setTanggalKeputusan(LocalDateTime.now());

        return ReturResponseDTO.fromEntity(returPenjualanRepository.save(retur));
    }

    @Transactional(readOnly = true)
    public List<LaporanReturProdukResponseDTO> laporan(
            LocalDate startDate, LocalDate endDate, String geraiId) {

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate tidak boleh setelah endDate");
        }

        LocalDateTime start = (startDate != null ? startDate : DEFAULT_START).atStartOfDay();
        LocalDateTime end = (endDate != null ? endDate : DEFAULT_END).plusDays(1).atStartOfDay();
        String geraiFilter = hasText(geraiId)
                ? geraiService.getGeraiById(geraiId.trim()).getId()
                : null;

        Map<String, Long> terjual = new HashMap<>();
        for (Object[] row : detailTransaksiRepository.sumJumlahPerProdukByPeriode(
                StatusTransaksi.SELESAI, start, end, geraiFilter)) {
            terjual.put((String) row[0], ((Number) row[1]).longValue());
        }

        return detailReturRepository.laporanPerProduk(
                        StatusRetur.SELESAI, KondisiBarang.BAIK, KondisiBarang.RUSAK,
                        start, end, geraiFilter)
                .stream()
                .map(row -> {
                    String produkId = (String) row[0];
                    long baik = ((Number) row[2]).longValue();
                    long rusak = ((Number) row[3]).longValue();
                    long unitTerjual = terjual.getOrDefault(produkId, 0L);
                    long diretur = baik + rusak;
                    double persen = unitTerjual == 0
                            ? 0.0
                            : Math.round(diretur * 10000.0 / unitTerjual) / 100.0;
                    return new LaporanReturProdukResponseDTO(
                            produkId,
                            (String) row[1],
                            diretur,
                            baik,
                            rusak,
                            ((Number) row[4]).longValue(),
                            unitTerjual,
                            persen);
                })
                .toList();
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}