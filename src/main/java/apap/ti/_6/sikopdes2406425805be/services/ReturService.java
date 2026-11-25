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
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturDetailResponseDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturListResponseDTO;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.MetodeRefund;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import java.util.ArrayList;
import java.util.Locale;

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
    public ReturDetailResponseDTO getDetail(String id, AuthUser user) {
        ReturPenjualan retur = returPenjualanRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Retur", id));

        user.requireGerai(retur.getTransaksi().getGerai().getId());
        user.requireAnggota(retur.getTransaksi().getAnggotaId());

        return ReturDetailResponseDTO.fromEntity(retur);
    }

    @Transactional(readOnly = true)
    public List<ReturListResponseDTO> getAll(
            String geraiId,
            String anggotaId,
            String status,
            String metodeRefund,
            LocalDate startDate,
            LocalDate endDate,
            String search) {

        StatusRetur statusFilter = parseStatus(status);
        MetodeRefund metodeFilter = parseMetodeRefund(metodeRefund);

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate tidak boleh setelah endDate");
        }

        String keyword = hasText(search)
                ? "%" + search.trim().toLowerCase(Locale.ROOT) + "%"
                : null;

        Specification<ReturPenjualan> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (hasText(geraiId)) {
                predicates.add(cb.equal(root.get("transaksi").get("gerai").get("id"), geraiId.trim()));
            }
            if (hasText(anggotaId)) {
                predicates.add(cb.equal(root.get("transaksi").get("anggotaId"), anggotaId.trim()));
            }
            if (statusFilter != null) {
                predicates.add(cb.equal(root.get("status"), statusFilter));
            }
            if (metodeFilter != null) {
                predicates.add(cb.equal(root.get("metodeRefund"), metodeFilter));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("tanggalRetur"), startDate.atStartOfDay()));
            }
            if (endDate != null) {
                predicates.add(cb.lessThan(
                        root.get("tanggalRetur"), endDate.plusDays(1).atStartOfDay()));
            }
            if (keyword != null) {
                predicates.add(cb.like(cb.lower(root.get("transaksi").get("id")), keyword));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Sort sort = Sort.by(Sort.Direction.DESC, "tanggalRetur")
                .and(Sort.by(Sort.Direction.DESC, "id"));

        return returPenjualanRepository.findAll(spec, sort)
                .stream()
                .map(ReturListResponseDTO::fromEntity)
                .toList();
    }

    private StatusRetur parseStatus(String status) {
        if (!hasText(status)) {
            return null;
        }
        try {
            return StatusRetur.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(
                    "Status retur tidak valid: " + status
                    + ". Gunakan MENUNGGU_PERSETUJUAN, SELESAI, atau DITOLAK");
        }
    }

    private MetodeRefund parseMetodeRefund(String metode) {
        if (!hasText(metode)) {
            return null;
        }
        try {
            return MetodeRefund.valueOf(metode.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(
                    "Metode refund tidak valid: " + metode + ". Gunakan TUNAI atau KOREKSI_KLAIM");
        }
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