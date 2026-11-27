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
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturItemRequestDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.LayananDitolakException;
import apap.ti._6.sikopdes2406425805be.models.DetailRetur;
import apap.ti._6.sikopdes2406425805be.models.DetailTransaksi;
import apap.ti._6.sikopdes2406425805be.models.PengaturanRetur;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.MetodePembayaran;
import apap.ti._6.sikopdes2406425805be.repositories.TransaksiPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.security.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Function;
import java.util.stream.Collectors;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReturService {

    private static final LocalDate DEFAULT_START = LocalDate.of(2000, 1, 1);
    private static final LocalDate DEFAULT_END = LocalDate.of(2100, 12, 31);
    private static final Logger log = LoggerFactory.getLogger(ReturService.class);
    private static final String RETUR_ID_PREFIX = "RTR";

    private final ReturPenjualanRepository returPenjualanRepository;
    private final DetailReturRepository detailReturRepository;
    private final DetailTransaksiRepository detailTransaksiRepository;
    private final GeraiService geraiService;
    private final TransaksiPenjualanRepository transaksiPenjualanRepository;
    private final PengaturanReturService pengaturanReturService;
    private final StokService stokService;
    private final TagihanClient tagihanClient;
    private final TransactionTemplate transactionTemplate;
    private final ReentrantLock returLock = new ReentrantLock();

    public ReturService(
            ReturPenjualanRepository returPenjualanRepository,
            DetailReturRepository detailReturRepository,
            DetailTransaksiRepository detailTransaksiRepository,
            GeraiService geraiService,
            TransaksiPenjualanRepository transaksiPenjualanRepository,
            PengaturanReturService pengaturanReturService,
            StokService stokService,
            TagihanClient tagihanClient,
            PlatformTransactionManager transactionManager) {
        this.returPenjualanRepository = returPenjualanRepository;
        this.detailReturRepository = detailReturRepository;
        this.detailTransaksiRepository = detailTransaksiRepository;
        this.geraiService = geraiService;
        this.transaksiPenjualanRepository = transaksiPenjualanRepository;
        this.pengaturanReturService = pengaturanReturService;
        this.stokService = stokService;
        this.tagihanClient = tagihanClient;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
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


    private record ItemRencana(String detailId, int jumlah, KondisiBarang kondisi, long nilai) { }
    private record Rencana(String transaksiId, String klaimId, MetodePembayaran metode,
                        long total, boolean menunggu, List<ItemRencana> items) { }
    private record Keputusan(MetodeRefund metode, String koreksiId) { }

    public ReturResponseDTO buat(ReturCreateRequestDTO request, AuthUser user) {
        Set<String> unik = new HashSet<>();
        for (ReturItemRequestDTO i : request.getItems()) {
            if (!unik.add(i.getDetailTransaksiId().trim())) {
                throw new BadRequestException("Detail transaksi " + i.getDetailTransaksiId().trim()
                        + " muncul lebih dari satu kali");
            }
        }
        final String transaksiId = request.getTransaksiId().trim();
        final String alasan = request.getAlasan().trim();

        returLock.lock();
        String koreksiId = null;
        try {
            final Rencana rencana = transactionTemplate.execute(
                    s -> susunRencana(transaksiId, request, user, false));
            final String returId = nextReturId();

            MetodeRefund metode = null;
            if (!rencana.menunggu()) {
                metode = MetodeRefund.TUNAI;
                if (rencana.metode() == MetodePembayaran.TEMPO && hasText(rencana.klaimId())) {
                    TagihanClient.HasilKoreksi h = tagihanClient.koreksiKlaim(
                            rencana.klaimId(), rencana.total(), returId);
                    if (!h.klaimLunas()) {
                        metode = MetodeRefund.KOREKSI_KLAIM;
                        koreksiId = h.koreksiId();
                    }
                }
            }
            final Keputusan k = new Keputusan(metode, koreksiId);
            return transactionTemplate.execute(
                    s -> simpanRetur(returId, alasan, transaksiId, request, user, k));
        } catch (RuntimeException e) {
            if (koreksiId != null) {
                try {
                    tagihanClient.batalkanKoreksi(koreksiId, "Kompensasi: retur gagal disimpan di Gerai");
                    log.warn("Koreksi {} dibatalkan karena retur gagal disimpan: {}", koreksiId, e.getMessage());
                } catch (RuntimeException ex) {
                    log.error("GAGAL membatalkan koreksi klaim {}. Perlu pembatalan manual. Penyebab: {}",
                            koreksiId, ex.getMessage());
                }
            }
            throw e;
        } finally {
            returLock.unlock();
        }
    }

    private Rencana susunRencana(String transaksiId, ReturCreateRequestDTO request,
                                AuthUser user, boolean lock) {
        TransaksiPenjualan t = (lock
                ? transaksiPenjualanRepository.findWithLockById(transaksiId)
                : transaksiPenjualanRepository.findById(transaksiId))
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi", transaksiId));

        user.requireGerai(t.getGerai().getId());

        if (t.getStatus() != StatusTransaksi.SELESAI) {
            throw new LayananDitolakException("Transaksi " + t.getId() + " berstatus "
                    + t.getStatus() + " sehingga tidak dapat diretur. Hanya transaksi SELESAI yang dapat diretur");
        }

        PengaturanRetur p = pengaturanReturService.getPengaturanEntity();
        LocalDate batas = t.getTanggalTransaksi().toLocalDate().plusDays(p.getBatasHariRetur());
        if (LocalDate.now().isAfter(batas)) {
            throw new LayananDitolakException("Transaksi melewati batas waktu retur "
                    + p.getBatasHariRetur() + " hari (batas terakhir " + batas + ")");
        }

        Map<String, DetailTransaksi> detail = mapDetail(t.getId());
        List<ItemRencana> items = new ArrayList<>();
        long total = 0L;
        for (ReturItemRequestDTO i : request.getItems()) {
            String did = i.getDetailTransaksiId().trim();
            DetailTransaksi dt = detail.get(did);
            if (dt == null) {
                throw new BadRequestException("Detail transaksi " + did
                        + " tidak termasuk dalam transaksi " + t.getId());
            }
            if (i.getJumlah() == null || i.getJumlah() <= 0) {
                throw new BadRequestException("Jumlah retur untuk " + dt.getNamaProduk() + " harus lebih dari 0");
            }
            long sudah = detailReturRepository.sumJumlahByDetailTransaksi(
                    did, List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN));
            if (sudah + i.getJumlah() > dt.getJumlah()) {
                throw new BadRequestException("Jumlah retur " + dt.getNamaProduk() + " melebihi sisa yang dapat diretur ("
                        + (dt.getJumlah() - sudah) + " dari " + dt.getJumlah() + " dibeli)");
            }
            long nilai;
            try {
                nilai = Math.multiplyExact(dt.getHargaSatuan(), (long) i.getJumlah());
                total = Math.addExact(total, nilai);
            } catch (ArithmeticException e) {
                throw new BadRequestException("Nilai retur terlalu besar");
            }
            items.add(new ItemRencana(did, i.getJumlah(), i.getKondisi(), nilai));
        }

        boolean menunggu = user.role() == Role.KASIR && total > p.getBatasPersetujuan();
        return new Rencana(t.getId(), t.getKlaimId(), t.getMetodePembayaran(), total, menunggu, items);
    }

    private ReturResponseDTO simpanRetur(String returId, String alasan, String transaksiId,
                                        ReturCreateRequestDTO request, AuthUser user, Keputusan k) {
        // validasi ulang dengan lock pada transaksi
        Rencana rencana = susunRencana(transaksiId, request, user, true);
        TransaksiPenjualan t = transaksiPenjualanRepository.findById(transaksiId).orElseThrow();
        Map<String, DetailTransaksi> detail = mapDetail(transaksiId);

        ReturPenjualan r = new ReturPenjualan();
        r.setId(returId);
        r.setTransaksi(t);
        r.setAlasan(alasan);
        r.setStatus(rencana.menunggu() ? StatusRetur.MENUNGGU_PERSETUJUAN : StatusRetur.SELESAI);
        r.setMetodeRefund(rencana.menunggu() ? null : k.metode());
        r.setKoreksiKlaimId(k.koreksiId());
        r.setTotalRefund(rencana.total());
        r.setDibuatOleh(user.nama());

        for (ItemRencana ir : rencana.items()) {
            DetailRetur d = new DetailRetur();
            d.setDetailTransaksi(detail.get(ir.detailId()));
            d.setJumlah(ir.jumlah());
            d.setKondisi(ir.kondisi());
            d.setNilaiRefund(ir.nilai());
            r.addDetail(d);
        }
        ReturPenjualan saved = returPenjualanRepository.save(r);

        if (!rencana.menunggu()) {
            List<ItemRencana> baik = rencana.items().stream()
                    .filter(ir -> ir.kondisi() == KondisiBarang.BAIK)
                    .sorted(Comparator.comparing(ir -> detail.get(ir.detailId()).getProduk().getId()))
                    .toList();
            for (ItemRencana ir : baik) {
                DetailTransaksi dt = detail.get(ir.detailId());
                stokService.tambahStokDariRetur(t.getGerai(), dt.getProduk(), ir.jumlah(), returId);
            }
        }
        return ReturResponseDTO.fromEntity(saved);
    }

    private Map<String, DetailTransaksi> mapDetail(String transaksiId) {
        return detailTransaksiRepository.findByTransaksi_IdOrderByNamaProdukAsc(transaksiId).stream()
                .collect(Collectors.toMap(DetailTransaksi::getId, Function.identity()));
    }

    private String nextReturId() {
        int n = returPenjualanRepository.findMaxId()
                .map(id -> id.replaceAll("\\D", ""))
                .filter(s -> !s.isEmpty())
                .map(Integer::parseInt)
                .orElse(0);
        return RETUR_ID_PREFIX + String.format("%05d", n + 1);
    }

    private record PrasyaratSetuju(String klaimId, MetodePembayaran metode, long total) { }

    public ReturResponseDTO setujui(String id, AuthUser user) {
        returLock.lock();
        String koreksiId = null;
        try {
            final PrasyaratSetuju p = transactionTemplate.<PrasyaratSetuju>execute(s -> periksaSetujui(id));

            MetodeRefund metode = MetodeRefund.TUNAI;
            if (p.metode() == MetodePembayaran.TEMPO && hasText(p.klaimId())) {
                TagihanClient.HasilKoreksi h = tagihanClient.koreksiKlaim(p.klaimId(), p.total(), id);
                if (!h.klaimLunas()) {
                    metode = MetodeRefund.KOREKSI_KLAIM;
                    koreksiId = h.koreksiId();
                }
            }
            final Keputusan k = new Keputusan(metode, koreksiId);
            return transactionTemplate.<ReturResponseDTO>execute(s -> simpanPersetujuan(id, user, k));
        } catch (RuntimeException e) {
            if (koreksiId != null) {
                try {
                    tagihanClient.batalkanKoreksi(koreksiId, "Kompensasi: persetujuan retur gagal disimpan di Gerai");
                    log.warn("Koreksi {} dibatalkan karena persetujuan retur {} gagal: {}", koreksiId, id, e.getMessage());
                } catch (RuntimeException ex) {
                    log.error("GAGAL membatalkan koreksi klaim {}. Perlu pembatalan manual. Penyebab: {}",
                            koreksiId, ex.getMessage());
                }
            }
            throw e;
        } finally {
            returLock.unlock();
        }
    }

    private PrasyaratSetuju periksaSetujui(String id) {
        ReturPenjualan r = returPenjualanRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Retur", id));

        if (r.getStatus() != StatusRetur.MENUNGGU_PERSETUJUAN) {
            throw new InvalidReturStatusException(r.getId(), r.getStatus());
        }

        TransaksiPenjualan t = r.getTransaksi();
        if (t.getStatus() != StatusTransaksi.SELESAI) {
            throw new LayananDitolakException("Transaksi " + t.getId() + " berstatus "
                    + t.getStatus() + " sehingga retur tidak dapat disetujui");
        }

        for (DetailRetur d : r.getDetails()) {
            DetailTransaksi dt = d.getDetailTransaksi();
            long kumulatif = detailReturRepository.sumJumlahByDetailTransaksi(
                    dt.getId(), List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN));
            if (kumulatif > dt.getJumlah()) {
                throw new LayananDitolakException("Retur " + dt.getNamaProduk()
                        + " melebihi jumlah dibeli (" + kumulatif + " dari " + dt.getJumlah() + ")");
            }
        }
        return new PrasyaratSetuju(t.getKlaimId(), t.getMetodePembayaran(), r.getTotalRefund());
    }

    private ReturResponseDTO simpanPersetujuan(String id, AuthUser user, Keputusan k) {
        ReturPenjualan r = returPenjualanRepository.findWithLockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Retur", id));
        if (r.getStatus() != StatusRetur.MENUNGGU_PERSETUJUAN) {
            throw new InvalidReturStatusException(r.getId(), r.getStatus());
        }
        periksaSetujui(id);

        TransaksiPenjualan t = r.getTransaksi();
        r.setStatus(StatusRetur.SELESAI);
        r.setMetodeRefund(k.metode());
        r.setKoreksiKlaimId(k.koreksiId());
        r.setDiputuskanOleh(user.nama());
        r.setTanggalKeputusan(LocalDateTime.now());

        List<DetailRetur> baik = r.getDetails().stream()
                .filter(d -> d.getKondisi() == KondisiBarang.BAIK)
                .sorted(Comparator.comparing(d -> d.getDetailTransaksi().getProduk().getId()))
                .toList();
        for (DetailRetur d : baik) {
            stokService.tambahStokDariRetur(
                    t.getGerai(), d.getDetailTransaksi().getProduk(), d.getJumlah(), r.getId());
        }
        return ReturResponseDTO.fromEntity(returPenjualanRepository.save(r));
    }
}