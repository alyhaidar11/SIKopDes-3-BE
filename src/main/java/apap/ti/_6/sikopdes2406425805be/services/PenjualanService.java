package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.anggota.AnggotaRefDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.DetailTransaksiResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.PembatalanPenjualanRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.PenjualanCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.PenjualanDetailResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.PenjualanItemRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.PenjualanResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.ReturTersediaResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.ReturTersediaResponseDTO.ItemReturTersedia;
import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.exceptions.InactiveResourceException;
import apap.ti._6.sikopdes2406425805be.exceptions.InvalidTransactionStatusException;
import apap.ti._6.sikopdes2406425805be.exceptions.LayananDitolakException;
import apap.ti._6.sikopdes2406425805be.exceptions.ResourceNotFoundException;
import apap.ti._6.sikopdes2406425805be.exceptions.ServiceUnavailableException;
import apap.ti._6.sikopdes2406425805be.models.DetailTransaksi;
import apap.ti._6.sikopdes2406425805be.models.DetailTransaksi.JenisHarga;
import apap.ti._6.sikopdes2406425805be.models.Gerai;
import apap.ti._6.sikopdes2406425805be.models.Produk;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.MetodePembayaran;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.StatusTransaksi;
import apap.ti._6.sikopdes2406425805be.repositories.DetailReturRepository;
import apap.ti._6.sikopdes2406425805be.repositories.DetailTransaksiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.TransaksiPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.ReturRingkasResponseDTO;
import apap.ti._6.sikopdes2406425805be.repositories.ReturPenjualanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.concurrent.locks.ReentrantLock;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PenjualanService {

    private static final String TRANSAKSI_ID_PREFIX = "TRX";
    private static final int TRANSAKSI_ID_DIGITS = 5;
    private static final String DETAIL_ID_PREFIX = "DTL";
    private static final int DETAIL_ID_DIGITS = 4;

    private final TransaksiPenjualanRepository transaksiPenjualanRepository;
    private final DetailTransaksiRepository detailTransaksiRepository;
    private final AnggotaService anggotaService;
    private final GeraiService geraiService;
    private final ProdukService produkService;
    private final StokService stokService;
    private final KeanggotaClient keanggotaClient;
    private final ReturPenjualanRepository returPenjualanRepository;

    private final DetailReturRepository detailReturRepository;
    private final PengaturanReturService pengaturanReturService;
    private static final Logger log = LoggerFactory.getLogger(PenjualanService.class);
    private static final String KATEGORI_KLAIM = "SEMBAKO";

    private final ReentrantLock checkoutLock = new ReentrantLock();
    private final TagihanClient tagihanClient;
    private final TransactionTemplate transactionTemplate;

    public PenjualanService(
            TransaksiPenjualanRepository transaksiPenjualanRepository,
            DetailTransaksiRepository detailTransaksiRepository,
            AnggotaService anggotaService,
            GeraiService geraiService,
            ProdukService produkService,
            StokService stokService,
            DetailReturRepository detailReturRepository,
            PengaturanReturService pengaturanReturService,
            KeanggotaClient keanggotaClient,
            ReturPenjualanRepository returPenjualanRepository,
            TagihanClient tagihanClient,
            PlatformTransactionManager transactionManager) {
        this.transaksiPenjualanRepository = transaksiPenjualanRepository;
        this.detailTransaksiRepository = detailTransaksiRepository;
        this.anggotaService = anggotaService;
        this.geraiService = geraiService;
        this.produkService = produkService;
        this.stokService = stokService;
        this.detailReturRepository = detailReturRepository;
        this.pengaturanReturService = pengaturanReturService;
        this.keanggotaClient = keanggotaClient;
        this.returPenjualanRepository = returPenjualanRepository;
        this.tagihanClient = tagihanClient;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Transactional(readOnly = true)
public List<PenjualanResponseDTO> getAll(
        String geraiId,
        String anggotaId,
        String status,
        String metodePembayaran,
        LocalDate startDate,
        LocalDate endDate,
        Long minTotal,
        Long maxTotal,
        String search) {

    StatusTransaksi statusFilter = parseStatus(status);
    MetodePembayaran metodeFilter = parseMetodePembayaran(metodePembayaran);

    if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
        throw new BadRequestException("startDate tidak boleh setelah endDate");
    }
    if (minTotal != null && maxTotal != null && minTotal > maxTotal) {
        throw new BadRequestException("minTotal tidak boleh lebih besar dari maxTotal");
    }

    String keyword = hasText(search)
            ? "%" + search.trim().toLowerCase(Locale.ROOT) + "%"
            : null;

    final Set<String> idAnggotaCocok = keyword == null
            ? Set.of()
            : keanggotaClient.cari(search.trim()).stream()
                    .map(AnggotaRefDTO::getId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

    Specification<TransaksiPenjualan> spec = (root, query, cb) -> {
        List<Predicate> predicates = new ArrayList<>();

        if (hasText(geraiId)) {
            predicates.add(cb.equal(root.get("gerai").get("id"), geraiId.trim()));
        }
        if (hasText(anggotaId)) {
            predicates.add(cb.equal(root.get("anggotaId"), anggotaId.trim()));
        }
        if (statusFilter != null) {
            predicates.add(cb.equal(root.get("status"), statusFilter));
        }
        if (metodeFilter != null) {
            predicates.add(cb.equal(root.get("metodePembayaran"), metodeFilter));
        }
        if (startDate != null) {
            predicates.add(cb.greaterThanOrEqualTo(
                    root.get("tanggalTransaksi"), startDate.atStartOfDay()));
        }
        if (endDate != null) {
            predicates.add(cb.lessThan(
                    root.get("tanggalTransaksi"), endDate.plusDays(1).atStartOfDay()));
        }
        if (minTotal != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("total"), minTotal));
        }
        if (maxTotal != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("total"), maxTotal));
        }
        if (keyword != null) {
            Predicate cocokId = cb.like(cb.lower(root.get("id")), keyword);
            if (idAnggotaCocok.isEmpty()) {
                predicates.add(cocokId);
            } else {
                predicates.add(cb.or(cocokId, root.get("anggotaId").in(idAnggotaCocok)));
            }
        }
        return cb.and(predicates.toArray(new Predicate[0]));
    };

    Sort sort = Sort.by(Sort.Direction.DESC, "tanggalTransaksi")
            .and(Sort.by(Sort.Direction.DESC, "id"));

    List<TransaksiPenjualan> daftar = transaksiPenjualanRepository.findAll(spec, sort);

    Set<String> idAnggota = daftar.stream()
            .map(TransaksiPenjualan::getAnggotaId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    Map<String, AnggotaRefDTO> dataAnggota = keanggotaClient.batch(idAnggota);

    return daftar.stream()
            .map(t -> PenjualanResponseDTO.fromEntity(
                    t,
                    t.getAnggotaId() != null ? dataAnggota.get(t.getAnggotaId()) : null))
            .toList();
}

    private MetodePembayaran parseMetodePembayaran(String metode) {
        if (!hasText(metode)) {
            return null;
        }
        try {
            return MetodePembayaran.valueOf(metode.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(
                    "Metode pembayaran tidak valid: " + metode + ". Gunakan TUNAI atau TEMPO");
        }
    }
    @Transactional(readOnly = true)
    public PenjualanDetailResponseDTO getDetail(String id, AuthUser user) {
        TransaksiPenjualan transaksi = transaksiPenjualanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi", id));

        user.requireGerai(transaksi.getGerai().getId());
        user.requireAnggota(transaksi.getAnggotaId());

        return buildDetail(transaksi, ambilAnggota(transaksi));
    }

    @Transactional
    public ReturTersediaResponseDTO getReturTersedia(String id, AuthUser user) {
        TransaksiPenjualan transaksi = transaksiPenjualanRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi", id));

        user.requireGerai(transaksi.getGerai().getId());

        int batasHari = pengaturanReturService.getPengaturanEntity().getBatasHariRetur();
        LocalDate batasTanggal = transaksi.getTanggalTransaksi().toLocalDate().plusDays(batasHari);

        if (transaksi.getStatus() == StatusTransaksi.DIBATALKAN) {
            return kosong(transaksi, batasHari, batasTanggal,
                    "Transaksi " + transaksi.getId() + " sudah dibatalkan sehingga tidak dapat diretur");
        }
        if (LocalDate.now().isAfter(batasTanggal)) {
            return kosong(transaksi, batasHari, batasTanggal,
                    "Transaksi melewati batas waktu retur " + batasHari
                    + " hari (batas terakhir " + batasTanggal + ")");
        }

        Map<String, Long> selesai = jumlahPerDetail(transaksi.getId(), StatusRetur.SELESAI);
        Map<String, Long> menunggu = jumlahPerDetail(transaksi.getId(), StatusRetur.MENUNGGU_PERSETUJUAN);

        List<ItemReturTersedia> items = detailTransaksiRepository
                .findByTransaksi_IdOrderByNamaProdukAsc(transaksi.getId())
                .stream()
                .map(d -> {
                    long diretur = selesai.getOrDefault(d.getId(), 0L);
                    long tertunda = menunggu.getOrDefault(d.getId(), 0L);
                    long sisa = Math.max(0L, d.getJumlah() - diretur - tertunda);
                    return new ItemReturTersedia(
                            d.getId(), d.getProduk().getId(), d.getNamaProduk(), d.getHargaSatuan(),
                            d.getJumlah(), diretur, tertunda, sisa);
                })
                .toList();

        boolean adaSisa = items.stream().anyMatch(i -> i.sisaDapatDiretur() > 0);
        String pesan = adaSisa ? null
                : "Seluruh item sudah diretur atau sedang menunggu persetujuan";

        return new ReturTersediaResponseDTO(
                transaksi.getId(), transaksi.getStatus().name(), transaksi.getTanggalTransaksi(),
                batasHari, batasTanggal, adaSisa, pesan, items);
    }

    private ReturTersediaResponseDTO kosong(
            TransaksiPenjualan transaksi, int batasHari, LocalDate batasTanggal, String pesan) {
        return new ReturTersediaResponseDTO(
                transaksi.getId(), transaksi.getStatus().name(), transaksi.getTanggalTransaksi(),
                batasHari, batasTanggal, false, pesan, List.of());
    }

    private Map<String, Long> jumlahPerDetail(String transaksiId, StatusRetur status) {
        Map<String, Long> hasil = new HashMap<>();
        for (Object[] row : detailReturRepository.sumJumlahPerDetailByTransaksi(transaksiId, List.of(status))) {
            hasil.put((String) row[0], ((Number) row[1]).longValue());
        }
        return hasil;
    }

    public PenjualanDetailResponseDTO checkout(PenjualanCreateRequestDTO request, AuthUser user) {
        List<PenjualanItemRequestDTO> items = request.getItems();
        if (items == null || items.isEmpty()) {
            throw new BadRequestException("Minimal satu item harus dipilih");
        }
        if (!hasText(request.getGeraiId())) {
            throw new BadRequestException("Gerai wajib dipilih");
        }

        MetodePembayaran metode = parseMetodePembayaran(request.getMetodePembayaran());
        if (metode == null) {
            metode = MetodePembayaran.TUNAI;
        }
        final MetodePembayaran metodeFinal = metode;
        final String anggotaId = hasText(request.getAnggotaId()) ? request.getAnggotaId().trim() : null;
        if (metode == MetodePembayaran.TEMPO && anggotaId == null) {
            throw new BadRequestException("Pembayaran TEMPO wajib memilih Anggota");
        }

        final Gerai gerai = geraiService.getGeraiAktifById(request.getGeraiId().trim());
        final AnggotaRefDTO anggota = anggotaId != null ? ambilAnggotaAktif(anggotaId) : null;
        final JenisHarga jenisHarga = anggota != null ? JenisHarga.ANGGOTA : JenisHarga.NORMAL;

        final List<ItemCheckout> itemCheckout = validasiDanHitung(gerai, items, jenisHarga);
        long hitung = 0L;
        for (ItemCheckout item : itemCheckout) {
            hitung = tambah(hitung, item.subtotal(), item.produk());
        }
        final long total = hitung;

        // ---- Fase tulis: id -> klaim KD5 (TEMPO) -> simpan lokal satu transaksi ----
        checkoutLock.lock();
        String klaimId = null;
        try {
            final String id = nextTransaksiId();
            if (metodeFinal == MetodePembayaran.TEMPO) {
                klaimId = tagihanClient.buatKlaim(
                        anggotaId, total, LocalDateTime.now(), KATEGORI_KLAIM,
                        "Belanja di " + gerai.getNama() + " (" + id + ")", id);
            }
            final String klaimFinal = klaimId;
            return transactionTemplate.execute(status ->
                    simpanCheckout(id, gerai, anggota, anggotaId, metodeFinal, klaimFinal,
                            jenisHarga, itemCheckout, total, user));
        } catch (RuntimeException e) {
            if (klaimId != null) {
                batalkanKlaimKompensasi(klaimId, e);
            }
            throw e;
        } finally {
            checkoutLock.unlock();
        }
    }

    private PenjualanDetailResponseDTO simpanCheckout(
            String id, Gerai gerai, AnggotaRefDTO anggota, String anggotaId,
            MetodePembayaran metode, String klaimId, JenisHarga jenisHarga,
            List<ItemCheckout> itemCheckout, long total, AuthUser user) {

        TransaksiPenjualan transaksi = new TransaksiPenjualan();
        transaksi.setId(id);
        transaksi.setGerai(gerai);
        transaksi.setKasirId(user.id());
        transaksi.setNamaKasir(user.nama());
        transaksi.setAnggotaId(anggota != null ? anggotaId : null);
        transaksi.setMetodePembayaran(metode);
        transaksi.setKlaimId(klaimId);
        transaksi.setStatus(StatusTransaksi.SELESAI);
        transaksi.setTotal(total);
        TransaksiPenjualan saved = transaksiPenjualanRepository.save(transaksi);

        int nomorDetail = lastNumber(
                detailTransaksiRepository.findTopByOrderByIdDesc().map(DetailTransaksi::getId),
                DETAIL_ID_PREFIX);

        List<DetailTransaksi> daftarDetail = new ArrayList<>();
        for (ItemCheckout item : itemCheckout) {
            nomorDetail++;
            DetailTransaksi detail = new DetailTransaksi();
            detail.setId(formatId(DETAIL_ID_PREFIX, DETAIL_ID_DIGITS, nomorDetail));
            detail.setTransaksi(saved);
            detail.setProduk(item.produk());
            detail.setNamaProduk(item.produk().getNama());
            detail.setJumlah(item.jumlah());
            detail.setJenisHarga(jenisHarga);
            detail.setHargaSatuan(item.hargaSatuan());
            detail.setSubtotal(item.subtotal());
            daftarDetail.add(detail);
        }
        detailTransaksiRepository.saveAll(daftarDetail);

        for (ItemCheckout item : itemCheckout) {
            stokService.kurangiStokUntukPenjualan(gerai, item.produk(), item.jumlah(), saved.getId());
        }

        return buildDetail(saved, anggota);
    }

    private AnggotaRefDTO ambilAnggotaAktif(String anggotaId) {
        AnggotaRefDTO anggota;
        try {
            anggota = keanggotaClient.detail(anggotaId);
        } catch (ResourceNotFoundException e) {
            throw new InactiveResourceException(e.getMessage());
        }
        if (!"AKTIF".equalsIgnoreCase(anggota.getStatusKeanggotaan())) {
            throw new InactiveResourceException(
                    "Anggota " + anggota.getNomorAnggota() + " berstatus "
                    + anggota.getStatusKeanggotaan() + " sehingga tidak dapat digunakan pada transaksi. "
                    + "Jika sesuai, proses transaksi sebagai pembeli umum tanpa memilih Anggota");
        }
        return anggota;
    }

    private void batalkanKlaimKompensasi(String klaimId, RuntimeException penyebab) {
        try {
            tagihanClient.batalkanKlaim(klaimId, "Kompensasi: checkout gagal disimpan di Gerai");
            log.warn("Klaim {} dibatalkan karena checkout gagal: {}", klaimId, penyebab.getMessage());
        } catch (RuntimeException ex) {
            log.error("GAGAL membatalkan klaim {} setelah checkout gagal. Perlu pembatalan manual. Penyebab: {}",
                    klaimId, ex.getMessage());
        }
    }

    public PenjualanDetailResponseDTO batal(String id, PembatalanPenjualanRequestDTO request, AuthUser user) {
        final String alasan = request.getAlasanPembatalan() == null ? "" : request.getAlasanPembatalan().trim();
        if (alasan.isEmpty()) {
            throw new BadRequestException("Alasan pembatalan wajib diisi");
        }

        record Prasyarat(String klaimId, MetodePembayaran metode) { }
        Prasyarat p = transactionTemplate.execute(status -> {
            TransaksiPenjualan t = transaksiPenjualanRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Transaksi", id));
            user.requireGerai(t.getGerai().getId());
            if (t.getStatus() != StatusTransaksi.SELESAI) {
                throw new InvalidTransactionStatusException(t.getId(), t.getStatus());
            }
            periksaTidakAdaRetur(id);
            return new Prasyarat(t.getKlaimId(), t.getMetodePembayaran());
        });

        boolean klaimDibatalkan = false;
        if (p.metode() == MetodePembayaran.TEMPO && hasText(p.klaimId())) {
            tagihanClient.batalkanKlaim(p.klaimId(), "Pembatalan transaksi " + id + ": " + alasan);
            klaimDibatalkan = true;
        }

        try {
            return transactionTemplate.execute(status -> simpanPembatalan(id, alasan));
        } catch (RuntimeException e) {
            if (klaimDibatalkan) {
                log.error("Klaim {} sudah dibatalkan di KD5 tetapi pembatalan transaksi {} gagal disimpan: {}. "
                        + "Kirim ulang permintaan batal (idempoten) setelah masalah diperbaiki.",
                        p.klaimId(), id, e.getMessage());
            }
            throw e;
        }
    }

    private PenjualanDetailResponseDTO simpanPembatalan(String id, String alasan) {
        TransaksiPenjualan transaksi = transaksiPenjualanRepository.findWithLockById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaksi", id));

        if (transaksi.getStatus() != StatusTransaksi.SELESAI) {
            throw new InvalidTransactionStatusException(transaksi.getId(), transaksi.getStatus());
        }
        periksaTidakAdaRetur(id);

        List<DetailTransaksi> daftarDetail = new ArrayList<>(
                detailTransaksiRepository.findByTransaksi_IdOrderByNamaProdukAsc(transaksi.getId()));
        daftarDetail.sort(Comparator.comparing(d -> d.getProduk().getId()));

        for (DetailTransaksi detail : daftarDetail) {
            stokService.kembalikanStokDariPembatalan(
                    transaksi.getGerai(), detail.getProduk(), detail.getJumlah(), transaksi.getId());
        }

        transaksi.setStatus(StatusTransaksi.DIBATALKAN);
        transaksi.setTanggalPembatalan(LocalDateTime.now());
        transaksi.setAlasanPembatalan(alasan);
        TransaksiPenjualan saved = transaksiPenjualanRepository.save(transaksi);

        return buildDetail(saved, ambilAnggota(saved));
    }

    private void periksaTidakAdaRetur(String transaksiId) {
        if (returPenjualanRepository.existsByTransaksiIdAndStatusIn(
                transaksiId, List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN))) {
            throw new LayananDitolakException("Transaksi sudah memiliki retur");
        }
    }

    private List<ItemCheckout> validasiDanHitung(
            Gerai gerai,
            List<PenjualanItemRequestDTO> items,
            JenisHarga jenisHarga) {

        Set<String> sudahAda = new HashSet<>();
        for (PenjualanItemRequestDTO item : items) {
            if (item == null || !hasText(item.getProdukId())) {
                throw new BadRequestException("Produk wajib dipilih pada setiap item");
            }
            if (!sudahAda.add(item.getProdukId().trim())) {
                throw new BadRequestException(
                        "Produk dengan id " + item.getProdukId().trim()
                        + " muncul lebih dari satu kali. Setiap Produk hanya boleh satu baris item");
            }
        }

        List<ItemCheckout> hasil = new ArrayList<>();
        for (PenjualanItemRequestDTO item : items) {
            String produkId = item.getProdukId().trim();
            Integer jumlah = item.getJumlah();

            Produk produk = produkService.getProdukAktifById(produkId);

            if (jumlah == null || jumlah <= 0) {
                throw new BadRequestException(
                        "Jumlah untuk Produk " + produk.getNama() + " harus lebih dari 0");
            }

            stokService.validasiStokTersedia(gerai, produk, jumlah);

            long hargaSatuan = jenisHarga == JenisHarga.ANGGOTA
                    ? produk.getHargaAnggota()
                    : produk.getHargaNormal();
            long subtotal = kali(hargaSatuan, jumlah, produk);

            hasil.add(new ItemCheckout(produk, jumlah, hargaSatuan, subtotal));
        }

        hasil.sort(Comparator.comparing(i -> i.produk().getId()));
        return hasil;
    }

    private PenjualanDetailResponseDTO buildDetail(TransaksiPenjualan transaksi, AnggotaRefDTO anggota) {
       
        Map<String, Long> diretur = jumlahPerDetail(transaksi.getId(), StatusRetur.SELESAI);

        List<DetailTransaksiResponseDTO> detail = detailTransaksiRepository
                .findByTransaksi_IdOrderByNamaProdukAsc(transaksi.getId())
                .stream()
                .map(d -> DetailTransaksiResponseDTO.fromEntity(d, diretur.getOrDefault(d.getId(), 0L)))
                .toList();

        List<ReturRingkasResponseDTO> daftarRetur = returPenjualanRepository
                .findByTransaksiIdOrderByTanggalReturDesc(transaksi.getId())
                .stream()
                .map(ReturRingkasResponseDTO::fromEntity)
                .toList();

        return PenjualanDetailResponseDTO.fromEntity(transaksi, anggota, detail, daftarRetur);
    }

    private AnggotaRefDTO ambilAnggota(TransaksiPenjualan transaksi) {
        String id = transaksi.getAnggotaId();
        if (!hasText(id)) {
            return null;
        }
        try {
            return keanggotaClient.batch(Set.of(id)).get(id);
        } catch (ServiceUnavailableException e) {
            return null;
        }
    }

    private long kali(long harga, int jumlah, Produk produk) {
        try {
            return Math.multiplyExact(harga, (long) jumlah);
        } catch (ArithmeticException e) {
            throw new BadRequestException("Nilai transaksi untuk Produk " + produk.getNama() + " terlalu besar");
        }
    }

    private long tambah(long a, long b, Produk produk) {
        try {
            return Math.addExact(a, b);
        } catch (ArithmeticException e) {
            throw new BadRequestException("Total transaksi terlalu besar (terakhir pada Produk " + produk.getNama() + ")");
        }
    }

    private StatusTransaksi parseStatus(String status) {
        if (!hasText(status)) {
            return null;
        }
        try {
            return StatusTransaksi.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(
                    "Status transaksi tidak valid: " + status + ". Gunakan SELESAI atau DIBATALKAN");
        }
    }

    private String nextTransaksiId() {
        int next = lastNumber(
                transaksiPenjualanRepository.findTopByOrderByIdDesc().map(TransaksiPenjualan::getId),
                TRANSAKSI_ID_PREFIX) + 1;
        return formatId(TRANSAKSI_ID_PREFIX, TRANSAKSI_ID_DIGITS, next);
    }

    private int lastNumber(java.util.Optional<String> lastId, String prefix) {
        return lastId.map(id -> {
            try {
                return Integer.parseInt(id.substring(prefix.length()));
            } catch (RuntimeException e) {
                throw new IllegalStateException("Format ID tidak dikenali: " + id);
            }
        }).orElse(0);
    }

    private String formatId(String prefix, int digits, int number) {
        if (number > (int) Math.pow(10, digits) - 1) {
            throw new IllegalStateException("Kapasitas ID " + prefix + " sudah penuh");
        }
        return prefix + String.format("%0" + digits + "d", number);
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private record ItemCheckout(Produk produk, int jumlah, long hargaSatuan, long subtotal) {
    }
}