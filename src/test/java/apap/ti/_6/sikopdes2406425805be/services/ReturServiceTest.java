package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.exceptions.ForbiddenException;
import apap.ti._6.sikopdes2406425805be.exceptions.InvalidReturStatusException;
import apap.ti._6.sikopdes2406425805be.exceptions.LayananDitolakException;
import apap.ti._6.sikopdes2406425805be.exceptions.ResourceNotFoundException;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturItemRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturPenolakanRequestDTO;
import apap.ti._6.sikopdes2406425805be.models.DetailRetur;
import apap.ti._6.sikopdes2406425805be.models.DetailTransaksi;
import apap.ti._6.sikopdes2406425805be.models.Gerai;
import apap.ti._6.sikopdes2406425805be.models.PengaturanRetur;
import apap.ti._6.sikopdes2406425805be.models.Produk;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.MetodeRefund;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.MetodePembayaran;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.StatusTransaksi;
import apap.ti._6.sikopdes2406425805be.repositories.DetailReturRepository;
import apap.ti._6.sikopdes2406425805be.repositories.DetailTransaksiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.ReturPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.repositories.TransaksiPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import apap.ti._6.sikopdes2406425805be.security.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class ReturServiceTest {

    @Mock
    private ReturPenjualanRepository returPenjualanRepository;
    @Mock
    private DetailReturRepository detailReturRepository;
    @Mock
    private DetailTransaksiRepository detailTransaksiRepository;
    @Mock
    private GeraiService geraiService;
    @Mock
    private TransaksiPenjualanRepository transaksiPenjualanRepository;
    @Mock
    private PengaturanReturService pengaturanReturService;
    @Mock
    private StokService stokService;
    @Mock
    private TagihanClient tagihanClient;
    @Mock
    private PlatformTransactionManager transactionManager;
    @InjectMocks
    private ReturService service;

    @Test
    void laporanRejectsReversedDateRangeBeforeQuerying() {
        assertThrows(BadRequestException.class, () -> service.laporan(
                java.time.LocalDate.of(2025, 2, 1), java.time.LocalDate.of(2025, 1, 1), null));
        verifyNoInteractions(detailTransaksiRepository, detailReturRepository, geraiService);
    }

    @Test
    void getAllRejectsInvalidRefundMethodBeforeQuerying() {
        assertThrows(BadRequestException.class, () -> service.getAll(
                null, null, null, "KARTU", null, null, null));
        verifyNoInteractions(returPenjualanRepository);
    }

    @Test
    void filtersAndMapsReturnsForListingAndDetail() {
        ReturPenjualan retur = retur("RTR00001", StatusRetur.SELESAI,
                transaksi("TRX00001", StatusTransaksi.SELESAI), List.of());
        when(returPenjualanRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenAnswer(invocation -> {
                    Specification<ReturPenjualan> spec = invocation.getArgument(0);
                    SpecificationTestSupport.evaluate(spec);
                    return List.of(retur);
                });
        when(returPenjualanRepository.findDetailById("RTR00001")).thenReturn(Optional.of(retur));

        var rows = service.getAll(" GRI0001 ", " ANG0001 ", "selesai", "tunai",
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(1), "TRX00001");
        var detail = service.getDetail("RTR00001",
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null));

        assertEquals(1, rows.size());
        assertEquals("TRX00001", rows.get(0).transaksiId());
        assertEquals("RTR00001", detail.id());
    }

    @Test
    void rejectsPendingReturnWithBlankRejectionReasonAndRejectsDuplicateDetails() {
        ReturPenjualan pending = retur("RTR00001", StatusRetur.MENUNGGU_PERSETUJUAN,
                transaksi("TRX00001", StatusTransaksi.SELESAI), List.of());
        when(returPenjualanRepository.findWithLockById("RTR00001")).thenReturn(Optional.of(pending));
        var blankReason = new ReturPenolakanRequestDTO();
        blankReason.setAlasanPenolakan("  ");
        assertThrows(BadRequestException.class, () -> service.tolak("RTR00001", blankReason,
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null)));

        ReturItemRequestDTO item = item("DTL0001", 1, DetailRetur.KondisiBarang.BAIK);
        ReturCreateRequestDTO duplicateRequest = request(List.of(item, item));
        assertThrows(BadRequestException.class, () -> service.buat(duplicateRequest,
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null)));
    }

    @Test
    void rejectsMissingOrAlreadyProcessedReturnsWhenRejecting() {
        when(returPenjualanRepository.findWithLockById("RTR-MISSING")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.tolak("RTR-MISSING",
                new ReturPenolakanRequestDTO(),
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null)));

        ReturPenjualan completed = retur("RTR-DONE", StatusRetur.SELESAI,
                transaksi("TRX00001", StatusTransaksi.SELESAI), List.of());
        when(returPenjualanRepository.findWithLockById("RTR-DONE")).thenReturn(Optional.of(completed));
        assertThrows(InvalidReturStatusException.class, () -> service.tolak("RTR-DONE",
                new ReturPenolakanRequestDTO(),
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null)));
    }

    @Test
    void detailRejectsMissingReturnAndEnforcesUserScope() {
        AuthUser admin = new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null);
        when(returPenjualanRepository.findDetailById("RTR-MISSING")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.getDetail("RTR-MISSING", admin));

        ReturPenjualan retur = retur("RTR00001", StatusRetur.SELESAI,
                transaksi("TRX00001", StatusTransaksi.SELESAI), List.of());
        retur.getTransaksi().setAnggotaId("ANG0001");
        when(returPenjualanRepository.findDetailById("RTR00001")).thenReturn(Optional.of(retur));

        assertThrows(ForbiddenException.class, () -> service.getDetail("RTR00001",
                new AuthUser("kasir", "kasir", "Kasir", Role.KASIR, null, "GRI9999", null)));
        assertThrows(ForbiddenException.class, () -> service.getDetail("RTR00001",
                new AuthUser("anggota", "anggota", "Anggota", Role.ANGGOTA, "ANG9999", null, null)));
    }

    @Test
    void rejectsInvalidStatusAndReversedListingDates() {
        assertThrows(BadRequestException.class, () -> service.getAll(
                null, null, "tidak-valid", null, null, null, null));
        assertThrows(BadRequestException.class, () -> service.getAll(
                null, null, null, null, LocalDate.of(2025, 2, 1), LocalDate.of(2025, 1, 1), null));
        verifyNoInteractions(returPenjualanRepository);
    }

    @Test
    void rejectsPendingReturnWhenReasonIsBlankAndPersistsValidRejection() {
        ReturPenjualan pending = retur("RTR00001", StatusRetur.MENUNGGU_PERSETUJUAN,
                transaksi("TRX00001", StatusTransaksi.SELESAI), List.of());
        when(returPenjualanRepository.findWithLockById("RTR00001")).thenReturn(Optional.of(pending));
        when(returPenjualanRepository.save(pending)).thenReturn(pending);
        var request = new ReturPenolakanRequestDTO();
        request.setAlasanPenolakan("  data tidak sesuai ");

        var result = service.tolak("RTR00001", request,
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null));

        assertEquals(StatusRetur.DITOLAK, result.status());
        assertEquals("data tidak sesuai", result.alasanPenolakan());
        assertEquals("Admin", pending.getDiputuskanOleh());
    }

    @Test
    void laporanCombinesSalesAndReturnDataAndCalculatesPercentage() {
        when(detailTransaksiRepository.sumJumlahPerProdukByPeriode(
                eq(StatusTransaksi.SELESAI), any(), any(), eq(null)))
                .thenReturn(List.<Object[]>of(new Object[]{"BRG0001", 20L}));
        when(detailReturRepository.laporanPerProduk(
                eq(StatusRetur.SELESAI), eq(DetailRetur.KondisiBarang.BAIK),
                eq(DetailRetur.KondisiBarang.RUSAK), any(), any(), eq(null)))
                .thenReturn(List.<Object[]>of(new Object[]{"BRG0001", "Beras", 2L, 1L, 300L}));

        var report = service.laporan(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 1, 31), null);

        assertEquals(3L, report.get(0).unitDiretur());
        assertEquals(20L, report.get(0).unitTerjual());
        assertEquals(15.0, report.get(0).persentaseRetur());
    }

    @Test
    void laporanUsesDefaultDatesGeraiFilterAndZeroSalesPercentage() {
        Gerai gerai = gerai();
        when(geraiService.getGeraiById("GRI0001")).thenReturn(gerai);
        when(detailTransaksiRepository.sumJumlahPerProdukByPeriode(
                eq(StatusTransaksi.SELESAI), any(), any(), eq("GRI0001")))
                .thenReturn(List.of());
        when(detailReturRepository.laporanPerProduk(
                eq(StatusRetur.SELESAI), eq(DetailRetur.KondisiBarang.BAIK),
                eq(DetailRetur.KondisiBarang.RUSAK), any(), any(), eq("GRI0001")))
                .thenReturn(List.<Object[]>of(new Object[]{"BRG0001", "Beras", 1L, 2L, 300L}));

        var report = service.laporan(null, null, " GRI0001 ");

        assertEquals(1, report.size());
        assertEquals(3L, report.get(0).unitDiretur());
        assertEquals(0.0, report.get(0).persentaseRetur());
        verify(geraiService).getGeraiById("GRI0001");
    }

    @Test
    void createRejectsMissingCancelledAndExpiredTransactions() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        when(transaksiPenjualanRepository.findById("TRX00001")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.buat(
                request(List.of(item("DTL0001", 1, DetailRetur.KondisiBarang.BAIK))),
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null)));

        TransaksiPenjualan cancelled = transaksi("TRX00001", StatusTransaksi.DIBATALKAN);
        when(transaksiPenjualanRepository.findById("TRX00001")).thenReturn(Optional.of(cancelled));
        assertThrows(LayananDitolakException.class, () -> service.buat(
                request(List.of(item("DTL0001", 1, DetailRetur.KondisiBarang.BAIK))),
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null)));

        TransaksiPenjualan expired = transaksi("TRX00001", StatusTransaksi.SELESAI);
        setTanggalTransaksi(expired, LocalDateTime.now().minusDays(30));
        when(transaksiPenjualanRepository.findById("TRX00001")).thenReturn(Optional.of(expired));
        when(pengaturanReturService.getPengaturanEntity()).thenReturn(new PengaturanRetur());
        assertThrows(LayananDitolakException.class, () -> service.buat(
                request(List.of(item("DTL0001", 1, DetailRetur.KondisiBarang.BAIK))),
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null)));
    }

    @Test
    void createRejectsUnknownDetailsInvalidQuantityExcessAndOverflow() {
        TransaksiPenjualan transaksi = transaksi("TRX00001", StatusTransaksi.SELESAI);
        DetailTransaksi detail = detail(transaksi);
        AuthUser admin = new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null);

        prepareCreate(transaksi, List.of());
        assertThrows(BadRequestException.class, () -> service.buat(
                request(List.of(item("DTL0001", 1, DetailRetur.KondisiBarang.BAIK))), admin));

        prepareCreate(transaksi, List.of(detail));
        ReturItemRequestDTO missingQuantity = item("DTL0001", 1, DetailRetur.KondisiBarang.BAIK);
        missingQuantity.setJumlah(null);
        assertThrows(BadRequestException.class, () -> service.buat(request(List.of(missingQuantity)), admin));
        assertThrows(BadRequestException.class, () -> service.buat(
                request(List.of(item("DTL0001", 0, DetailRetur.KondisiBarang.BAIK))), admin));

        when(detailReturRepository.sumJumlahByDetailTransaksi(
                "DTL0001", List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN)))
                .thenReturn(2L);
        assertThrows(BadRequestException.class, () -> service.buat(
                request(List.of(item("DTL0001", 1, DetailRetur.KondisiBarang.BAIK))), admin));

        detail.setHargaSatuan(Long.MAX_VALUE);
        when(detailReturRepository.sumJumlahByDetailTransaksi(
                "DTL0001", List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN)))
                .thenReturn(0L);
        assertThrows(BadRequestException.class, () -> service.buat(
                request(List.of(item("DTL0001", 2, DetailRetur.KondisiBarang.BAIK))), admin));
    }

    @Test
    void createsImmediateCashRefundAndRestocksGoodItems() {
        TransaksiPenjualan transaksi = transaksi("TRX00002", StatusTransaksi.SELESAI);
        DetailTransaksi detail = detail(transaksi);
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        when(transaksiPenjualanRepository.findById("TRX00002")).thenReturn(Optional.of(transaksi));
        when(transaksiPenjualanRepository.findWithLockById("TRX00002")).thenReturn(Optional.of(transaksi));
        when(detailTransaksiRepository.findByTransaksi_IdOrderByNamaProdukAsc("TRX00002"))
                .thenReturn(List.of(detail));
        when(detailReturRepository.sumJumlahByDetailTransaksi(
                "DTL0001", List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN)))
                .thenReturn(0L);
        when(pengaturanReturService.getPengaturanEntity()).thenReturn(new PengaturanRetur());
        when(returPenjualanRepository.findMaxId()).thenReturn(Optional.empty());
        when(returPenjualanRepository.save(any(ReturPenjualan.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        ReturCreateRequestDTO request = request(List.of(item(
                "DTL0001", 1, DetailRetur.KondisiBarang.BAIK)));
        request.setTransaksiId(" TRX00002 ");
        request.setAlasan(" retur barang ");

        var result = service.buat(request,
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null));

        assertEquals("RTR00001", result.id());
        assertEquals(StatusRetur.SELESAI, result.status());
        assertEquals(MetodeRefund.TUNAI, result.metodeRefund());
        assertEquals(100L, result.totalRefund());
        verify(stokService).tambahStokDariRetur(
                transaksi.getGerai(), detail.getProduk(), 1, "RTR00001");
    }

    @Test
    void createsPendingCashierReturnWithoutRefundOrRestock() {
        TransaksiPenjualan transaksi = transaksi("TRX00001", StatusTransaksi.SELESAI);
        DetailTransaksi detail = detail(transaksi);
        prepareCreate(transaksi, List.of(detail));
        PengaturanRetur pengaturan = new PengaturanRetur();
        pengaturan.setBatasPersetujuan(50L);
        when(pengaturanReturService.getPengaturanEntity()).thenReturn(pengaturan);
        when(returPenjualanRepository.findMaxId()).thenReturn(Optional.of("RTR00009"));
        when(returPenjualanRepository.save(any(ReturPenjualan.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        AuthUser kasir = new AuthUser("kasir", "kasir", "Kasir", Role.KASIR, null, "GRI0001", null);

        var result = service.buat(request(List.of(
                item("DTL0001", 1, DetailRetur.KondisiBarang.BAIK))), kasir);

        assertEquals("RTR00010", result.id());
        assertEquals(StatusRetur.MENUNGGU_PERSETUJUAN, result.status());
        assertNull(result.metodeRefund());
        verifyNoInteractions(tagihanClient);
        verifyNoInteractions(stokService);
    }

    @Test
    void createsTempoReturnWithClaimCorrection() {
        TransaksiPenjualan transaksi = transaksi("TRX00001", StatusTransaksi.SELESAI);
        transaksi.setMetodePembayaran(MetodePembayaran.TEMPO);
        transaksi.setKlaimId("CLM-1");
        DetailTransaksi detail = detail(transaksi);
        prepareCreate(transaksi, List.of(detail));
        when(returPenjualanRepository.findMaxId()).thenReturn(Optional.empty());
        when(returPenjualanRepository.save(any(ReturPenjualan.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(tagihanClient.koreksiKlaim("CLM-1", 100L, "RTR00001"))
                .thenReturn(new TagihanClient.HasilKoreksi("KOR-1", false));

        var result = service.buat(request(List.of(
                item("DTL0001", 1, DetailRetur.KondisiBarang.BAIK))),
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null));

        assertEquals(MetodeRefund.KOREKSI_KLAIM, result.metodeRefund());
        verify(tagihanClient).koreksiKlaim("CLM-1", 100L, "RTR00001");
        verify(stokService).tambahStokDariRetur(transaksi.getGerai(), detail.getProduk(), 1, "RTR00001");
    }

    @Test
    void compensatesClaimCorrectionWhenReturnCannotBeSaved() {
        TransaksiPenjualan transaksi = transaksi("TRX00001", StatusTransaksi.SELESAI);
        transaksi.setMetodePembayaran(MetodePembayaran.TEMPO);
        transaksi.setKlaimId("CLM-1");
        prepareCreate(transaksi, List.of(detail(transaksi)));
        when(tagihanClient.koreksiKlaim("CLM-1", 100L, "RTR00001"))
                .thenReturn(new TagihanClient.HasilKoreksi("KOR-1", false));
        when(returPenjualanRepository.save(any(ReturPenjualan.class)))
                .thenThrow(new IllegalStateException("database unavailable"));
        doThrow(new IllegalStateException("tagihan unavailable"))
                .when(tagihanClient).batalkanKoreksi(
                        "KOR-1", "Kompensasi: retur gagal disimpan di Gerai");

        assertThrows(IllegalStateException.class, () -> service.buat(request(List.of(
                item("DTL0001", 1, DetailRetur.KondisiBarang.BAIK))),
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null)));

        verify(tagihanClient).batalkanKoreksi(
                "KOR-1", "Kompensasi: retur gagal disimpan di Gerai");
    }

    @Test
    void approvesPendingCashReturnAndRestocksGoodItems() {
        TransaksiPenjualan transaksi = transaksi("TRX00003", StatusTransaksi.SELESAI);
        DetailTransaksi detail = detail(transaksi);
        DetailRetur item = new DetailRetur();
        item.setDetailTransaksi(detail);
        item.setJumlah(1);
        item.setKondisi(DetailRetur.KondisiBarang.BAIK);
        item.setNilaiRefund(100L);
        ReturPenjualan pending = retur(
                "RTR00002", StatusRetur.MENUNGGU_PERSETUJUAN, transaksi, List.of(item));
        pending.setTotalRefund(100L);
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        when(returPenjualanRepository.findDetailById("RTR00002")).thenReturn(Optional.of(pending));
        when(returPenjualanRepository.findWithLockById("RTR00002")).thenReturn(Optional.of(pending));
        when(detailReturRepository.sumJumlahByDetailTransaksi(
                "DTL0001", List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN)))
                .thenReturn(1L);
        when(returPenjualanRepository.save(pending)).thenReturn(pending);

        var result = service.setujui("RTR00002",
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null));

        assertEquals(StatusRetur.SELESAI, result.status());
        assertEquals(MetodeRefund.TUNAI, result.metodeRefund());
        assertEquals("Admin", result.diputuskanOleh());
        verify(stokService).tambahStokDariRetur(
                transaksi.getGerai(), detail.getProduk(), 1, "RTR00002");
    }

    @Test
    void approvesTempoReturnUsingClaimCorrection() {
        TransaksiPenjualan transaksi = transaksi("TRX00003", StatusTransaksi.SELESAI);
        transaksi.setMetodePembayaran(MetodePembayaran.TEMPO);
        transaksi.setKlaimId("CLM-1");
        DetailTransaksi detail = detail(transaksi);
        DetailRetur itemRetur = detailRetur(detail, 1, DetailRetur.KondisiBarang.BAIK);
        ReturPenjualan pending = retur(
                "RTR00002", StatusRetur.MENUNGGU_PERSETUJUAN, transaksi, List.of(itemRetur));
        pending.setTotalRefund(100L);
        prepareApproval(pending, 1L);
        when(tagihanClient.koreksiKlaim("CLM-1", 100L, "RTR00002"))
                .thenReturn(new TagihanClient.HasilKoreksi("KOR-2", false));

        var result = service.setujui("RTR00002",
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null));

        assertEquals(StatusRetur.SELESAI, result.status());
        assertEquals(MetodeRefund.KOREKSI_KLAIM, result.metodeRefund());
        verify(tagihanClient).koreksiKlaim("CLM-1", 100L, "RTR00002");
        verify(stokService).tambahStokDariRetur(
                transaksi.getGerai(), detail.getProduk(), 1, "RTR00002");
    }

    @Test
    void compensatesClaimCorrectionWhenApprovalCannotBeSaved() {
        TransaksiPenjualan transaksi = transaksi("TRX00003", StatusTransaksi.SELESAI);
        transaksi.setMetodePembayaran(MetodePembayaran.TEMPO);
        transaksi.setKlaimId("CLM-1");
        DetailTransaksi detail = detail(transaksi);
        ReturPenjualan pending = retur("RTR00002", StatusRetur.MENUNGGU_PERSETUJUAN,
                transaksi, List.of(detailRetur(detail, 1, DetailRetur.KondisiBarang.BAIK)));
        pending.setTotalRefund(100L);
        lenient().when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        lenient().when(returPenjualanRepository.findDetailById("RTR00002"))
                .thenReturn(Optional.of(pending));
        when(returPenjualanRepository.findWithLockById("RTR00002")).thenReturn(Optional.empty());
        when(detailReturRepository.sumJumlahByDetailTransaksi(
                "DTL0001", List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN)))
                .thenReturn(1L);
        when(tagihanClient.koreksiKlaim("CLM-1", 100L, "RTR00002"))
                .thenReturn(new TagihanClient.HasilKoreksi("KOR-2", false));
        doThrow(new IllegalStateException("tagihan unavailable"))
                .when(tagihanClient).batalkanKoreksi(
                        "KOR-2", "Kompensasi: persetujuan retur gagal disimpan di Gerai");

        assertThrows(ResourceNotFoundException.class, () -> service.setujui("RTR00002",
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null)));

        verify(tagihanClient).batalkanKoreksi(
                "KOR-2", "Kompensasi: persetujuan retur gagal disimpan di Gerai");
    }

    @Test
    void approvalRejectsMissingInvalidAndOverReturnedCases() {
        lenient().when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        AuthUser admin = new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null);
        when(returPenjualanRepository.findDetailById("RTR00002")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.setujui("RTR00002", admin));

        TransaksiPenjualan transaksi = transaksi("TRX00003", StatusTransaksi.SELESAI);
        DetailTransaksi detail = detail(transaksi);
        ReturPenjualan completed = retur("RTR00002", StatusRetur.SELESAI, transaksi, List.of());
        when(returPenjualanRepository.findDetailById("RTR00002")).thenReturn(Optional.of(completed));
        assertThrows(InvalidReturStatusException.class, () -> service.setujui("RTR00002", admin));

        transaksi.setStatus(StatusTransaksi.DIBATALKAN);
        ReturPenjualan pending = retur(
                "RTR00002", StatusRetur.MENUNGGU_PERSETUJUAN, transaksi,
                List.of(detailRetur(detail, 1, DetailRetur.KondisiBarang.BAIK)));
        when(returPenjualanRepository.findDetailById("RTR00002")).thenReturn(Optional.of(pending));
        assertThrows(LayananDitolakException.class, () -> service.setujui("RTR00002", admin));

        transaksi.setStatus(StatusTransaksi.SELESAI);
        when(detailReturRepository.sumJumlahByDetailTransaksi(
                "DTL0001", List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN)))
                .thenReturn(3L);
        assertThrows(LayananDitolakException.class, () -> service.setujui("RTR00002", admin));
    }

    private ReturCreateRequestDTO request(List<ReturItemRequestDTO> items) {
        ReturCreateRequestDTO request = new ReturCreateRequestDTO();
        request.setTransaksiId("TRX00001");
        request.setAlasan("uji retur");
        request.setItems(items);
        return request;
    }

    private ReturItemRequestDTO item(String detailId, int amount, DetailRetur.KondisiBarang condition) {
        ReturItemRequestDTO item = new ReturItemRequestDTO();
        item.setDetailTransaksiId(detailId);
        item.setJumlah(amount);
        item.setKondisi(condition);
        return item;
    }

    private TransaksiPenjualan transaksi(String id, StatusTransaksi status) {
        TransaksiPenjualan transaksi = new TransaksiPenjualan();
        transaksi.setId(id);
        transaksi.setGerai(gerai());
        transaksi.setStatus(status);
        transaksi.setMetodePembayaran(MetodePembayaran.TUNAI);
        transaksi.setTotal(200L);
        transaksi.setNamaKasir("Kasir");
        transaksi.setKasirId("kasir-1");
        invokeLifecycle(transaksi, "onCreate");
        return transaksi;
    }

    private Gerai gerai() {
        Gerai gerai = new Gerai();
        gerai.setId("GRI0001");
        gerai.setKodeGerai("TOKO-1");
        gerai.setNama("Toko Satu");
        gerai.setStatusAktif(true);
        return gerai;
    }

    private Produk produk() {
        Produk produk = new Produk();
        produk.setId("BRG0001");
        produk.setKodeProduk("BERAS");
        produk.setNama("Beras");
        produk.setHargaNormal(100L);
        produk.setHargaAnggota(80L);
        produk.setStatusAktif(true);
        return produk;
    }

    private DetailTransaksi detail(TransaksiPenjualan transaksi) {
        DetailTransaksi detail = new DetailTransaksi();
        detail.setId("DTL0001");
        detail.setTransaksi(transaksi);
        detail.setProduk(produk());
        detail.setNamaProduk("Beras");
        detail.setJumlah(2);
        detail.setHargaSatuan(100L);
        detail.setSubtotal(200L);
        detail.setJenisHarga(DetailTransaksi.JenisHarga.NORMAL);
        return detail;
    }

    private DetailRetur detailRetur(
            DetailTransaksi detail, int jumlah, DetailRetur.KondisiBarang kondisi) {
        DetailRetur item = new DetailRetur();
        item.setDetailTransaksi(detail);
        item.setJumlah(jumlah);
        item.setKondisi(kondisi);
        item.setNilaiRefund(100L * jumlah);
        return item;
    }

    private ReturPenjualan retur(
            String id, StatusRetur status, TransaksiPenjualan transaksi, List<DetailRetur> details) {
        ReturPenjualan retur = new ReturPenjualan();
        retur.setId(id);
        retur.setTransaksi(transaksi);
        retur.setStatus(status);
        retur.setMetodeRefund(MetodeRefund.TUNAI);
        retur.setTotalRefund(100L);
        retur.setAlasan("uji");
        retur.setDibuatOleh("Kasir");
        retur.setDetails(details);
        invokeLifecycle(retur, "onCreate");
        return retur;
    }

    private void invokeLifecycle(Object entity, String methodName) {
        try {
            var method = entity.getClass().getDeclaredMethod(methodName);
            method.setAccessible(true);
            method.invoke(entity);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private void prepareCreate(TransaksiPenjualan transaksi, List<DetailTransaksi> details) {
        lenient().when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        lenient().when(transaksiPenjualanRepository.findById("TRX00001"))
                .thenReturn(Optional.of(transaksi));
        lenient().when(transaksiPenjualanRepository.findWithLockById("TRX00001"))
                .thenReturn(Optional.of(transaksi));
        lenient().when(detailTransaksiRepository.findByTransaksi_IdOrderByNamaProdukAsc("TRX00001"))
                .thenReturn(details);
        lenient().when(detailReturRepository.sumJumlahByDetailTransaksi(
                anyString(), eq(List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN)))
        ).thenReturn(0L);
        lenient().when(pengaturanReturService.getPengaturanEntity()).thenReturn(new PengaturanRetur());
        lenient().when(returPenjualanRepository.findMaxId()).thenReturn(Optional.empty());
        lenient().when(returPenjualanRepository.save(any(ReturPenjualan.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void prepareApproval(ReturPenjualan pending, long jumlahDiretur) {
        lenient().when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        lenient().when(returPenjualanRepository.findDetailById(pending.getId()))
                .thenReturn(Optional.of(pending));
        lenient().when(returPenjualanRepository.findWithLockById(pending.getId()))
                .thenReturn(Optional.of(pending));
        lenient().when(detailReturRepository.sumJumlahByDetailTransaksi(
                anyString(), eq(List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN))))
                .thenReturn(jumlahDiretur);
        lenient().when(returPenjualanRepository.save(pending)).thenReturn(pending);
    }

    private void setTanggalTransaksi(TransaksiPenjualan transaksi, LocalDateTime tanggal) {
        try {
            var field = TransaksiPenjualan.class.getDeclaredField("tanggalTransaksi");
            field.setAccessible(true);
            field.set(transaksi, tanggal);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
