package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.penjualan.PenjualanCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.PenjualanItemRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.PembatalanPenjualanRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.anggota.AnggotaRefDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.models.DetailTransaksi;
import apap.ti._6.sikopdes2406425805be.models.Gerai;
import apap.ti._6.sikopdes2406425805be.models.Produk;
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
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class PenjualanServiceTest {

    @Mock
    private TransaksiPenjualanRepository transaksiPenjualanRepository;
    @Mock
    private DetailTransaksiRepository detailTransaksiRepository;
    @Mock
    private GeraiService geraiService;
    @Mock
    private ProdukService produkService;
    @Mock
    private StokService stokService;
    @Mock
    private DetailReturRepository detailReturRepository;
    @Mock
    private PengaturanReturService pengaturanReturService;
    @Mock
    private KeanggotaClient keanggotaClient;
    @Mock
    private ReturPenjualanRepository returPenjualanRepository;
    @Mock
    private TagihanClient tagihanClient;
    @Mock
    private PlatformTransactionManager transactionManager;
    @InjectMocks
    private PenjualanService service;

    @Test
    void checkoutRequiresAtLeastOneItemBeforeCallingDependencies() {
        var request = new PenjualanCreateRequestDTO();
        request.setGeraiId("GRI0001");
        request.setItems(List.of());
        var user = new AuthUser("1", "kasir", "Kasir", Role.KASIR, null, "GRI0001", null);

        assertThrows(BadRequestException.class, () -> service.checkout(request, user));
        verifyNoInteractions(transaksiPenjualanRepository, detailTransaksiRepository, geraiService,
                produkService, stokService, detailReturRepository, pengaturanReturService,
                keanggotaClient, returPenjualanRepository, tagihanClient, transactionManager);
    }

    @Test
    void getAllRejectsInvalidDateRangeBeforeCallingClients() {
        assertThrows(BadRequestException.class, () -> service.getAll(
                null, null, null, null,
                java.time.LocalDate.of(2025, 2, 1), java.time.LocalDate.of(2025, 1, 1),
                null, null, null));
        verifyNoInteractions(transaksiPenjualanRepository, keanggotaClient);
    }

    @Test
    void getAllEvaluatesFiltersAndMapsMemberDetailsFromMockedClient() {
        TransaksiPenjualan transaksi = transaksi("TRX00001", MetodePembayaran.TUNAI,
                StatusTransaksi.SELESAI, "ANG0001");
        AnggotaRefDTO anggota = new AnggotaRefDTO("ANG0001", "NO-1", "Anggota Satu", "AKTIF");
        when(keanggotaClient.cari("beras")).thenReturn(List.of(anggota));
        when(transaksiPenjualanRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenAnswer(invocation -> {
                    Specification<TransaksiPenjualan> spec = invocation.getArgument(0);
                    SpecificationTestSupport.evaluate(spec);
                    return List.of(transaksi);
                });
        when(keanggotaClient.batch(Set.of("ANG0001"))).thenReturn(Map.of("ANG0001", anggota));

        var result = service.getAll(" GRI0001 ", " ANG0001 ", "selesai", "tunai",
                LocalDate.now().minusDays(1), LocalDate.now().plusDays(1), 1L, 500L, " beras ");

        assertEquals(1, result.size());
        assertEquals("TRX00001", result.get(0).getId());
        assertEquals("Anggota Satu", result.get(0).getNamaAnggota());
        verify(keanggotaClient).cari("beras");
    }

    @Test
    void checkoutSavesCashTransactionAndReducesStock() {
        Gerai gerai = gerai();
        Produk produk = produk();
        when(geraiService.getGeraiAktifById("GRI0001")).thenReturn(gerai);
        when(produkService.getProdukAktifById("BRG0001")).thenReturn(produk);
        when(transaksiPenjualanRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(transaksiPenjualanRepository.save(any(TransaksiPenjualan.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(detailTransaksiRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(detailTransaksiRepository.findByTransaksi_IdOrderByNamaProdukAsc("TRX00001"))
                .thenReturn(List.of());
        when(detailReturRepository.sumJumlahPerDetailByTransaksi("TRX00001", List.of(StatusRetur.SELESAI)))
                .thenReturn(List.of());
        when(returPenjualanRepository.findByTransaksiIdOrderByTanggalReturDesc("TRX00001"))
                .thenReturn(List.of());
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());

        PenjualanCreateRequestDTO request = new PenjualanCreateRequestDTO();
        request.setGeraiId(" GRI0001 ");
        request.setMetodePembayaran("TUNAI");
        request.setItems(List.of(new PenjualanItemRequestDTO("BRG0001", 2)));
        var user = new AuthUser("kasir-1", "kasir", "Kasir", Role.KASIR, null, "GRI0001", null);

        var result = service.checkout(request, user);

        assertEquals("TRX00001", result.getId());
        assertEquals(200L, result.getTotal());
        assertEquals(StatusTransaksi.SELESAI, result.getStatus());
        verify(detailTransaksiRepository).saveAll(argThat(details -> details.iterator().hasNext()));
        verify(stokService).kurangiStokUntukPenjualan(gerai, produk, 2, "TRX00001");
    }

    @Test
    void detailAndReturnAvailabilityUseMemberAndReturnRows() {
        Gerai gerai = gerai();
        Produk produk = produk();
        TransaksiPenjualan transaksi = transaksi("TRX00002", MetodePembayaran.TUNAI,
                StatusTransaksi.SELESAI, "ANG0001");
        transaksi.setGerai(gerai);
        DetailTransaksi detail = detail("DTL0001", transaksi, produk, 5);
        AnggotaRefDTO anggota = new AnggotaRefDTO("ANG0001", "NO-1", "Anggota Satu", "AKTIF");
        when(transaksiPenjualanRepository.findById("TRX00002")).thenReturn(Optional.of(transaksi));
        when(keanggotaClient.batch(Set.of("ANG0001"))).thenReturn(Map.of("ANG0001", anggota));
        when(detailReturRepository.sumJumlahPerDetailByTransaksi(
                "TRX00002", List.of(StatusRetur.SELESAI)))
                .thenReturn(List.<Object[]>of(new Object[]{"DTL0001", 1L}));
        when(detailReturRepository.sumJumlahPerDetailByTransaksi(
                "TRX00002", List.of(StatusRetur.MENUNGGU_PERSETUJUAN)))
                .thenReturn(List.<Object[]>of(new Object[]{"DTL0001", 1L}));
        when(detailTransaksiRepository.findByTransaksi_IdOrderByNamaProdukAsc("TRX00002"))
                .thenReturn(List.of(detail));
        when(returPenjualanRepository.findByTransaksiIdOrderByTanggalReturDesc("TRX00002"))
                .thenReturn(List.of());
        when(pengaturanReturService.getPengaturanEntity()).thenReturn(new apap.ti._6.sikopdes2406425805be.models.PengaturanRetur());

        var detailResponse = service.getDetail("TRX00002",
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null));
        var returnResponse = service.getReturTersedia("TRX00002",
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null));

        assertEquals("Anggota Satu", detailResponse.getNamaAnggota());
        assertEquals(1, detailResponse.getDetailTransaksi().size());
        assertEquals(3L, returnResponse.items().get(0).sisaDapatDiretur());
        assertEquals(true, returnResponse.dapatDiretur());
    }

    @Test
    void canceledTransactionCannotBeReturned() {
        TransaksiPenjualan transaksi = transaksi("TRX00003", MetodePembayaran.TUNAI,
                StatusTransaksi.DIBATALKAN, null);
        when(transaksiPenjualanRepository.findById("TRX00003")).thenReturn(Optional.of(transaksi));
        when(pengaturanReturService.getPengaturanEntity()).thenReturn(new apap.ti._6.sikopdes2406425805be.models.PengaturanRetur());

        var result = service.getReturTersedia("TRX00003",
                new AuthUser("admin", "admin", "Admin", Role.ADMIN, null, null, null));

        assertEquals(false, result.dapatDiretur());
        assertEquals(List.of(), result.items());
    }

    @Test
    void cancellationRestoresStockAndPersistsReason() {
        Gerai gerai = gerai();
        Produk produk = produk();
        TransaksiPenjualan transaksi = transaksi("TRX00004", MetodePembayaran.TUNAI,
                StatusTransaksi.SELESAI, null);
        transaksi.setGerai(gerai);
        DetailTransaksi detail = detail("DTL0001", transaksi, produk, 2);
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        when(transaksiPenjualanRepository.findById("TRX00004")).thenReturn(Optional.of(transaksi));
        when(transaksiPenjualanRepository.findWithLockById("TRX00004")).thenReturn(Optional.of(transaksi));
        when(returPenjualanRepository.existsByTransaksiIdAndStatusIn(
                "TRX00004", List.of(StatusRetur.SELESAI, StatusRetur.MENUNGGU_PERSETUJUAN)))
                .thenReturn(false);
        when(detailTransaksiRepository.findByTransaksi_IdOrderByNamaProdukAsc("TRX00004"))
                .thenReturn(List.of(detail));
        when(detailReturRepository.sumJumlahPerDetailByTransaksi(
                "TRX00004", List.of(StatusRetur.SELESAI))).thenReturn(List.of());
        when(returPenjualanRepository.findByTransaksiIdOrderByTanggalReturDesc("TRX00004"))
                .thenReturn(List.of());
        when(transaksiPenjualanRepository.save(transaksi)).thenReturn(transaksi);

        var request = new PembatalanPenjualanRequestDTO();
        request.setAlasanPembatalan("  alasan  ");
        var result = service.batal("TRX00004", request,
                new AuthUser("kasir-1", "kasir", "Kasir", Role.KASIR, null, "GRI0001", null));

        assertEquals(StatusTransaksi.DIBATALKAN, result.getStatus());
        assertEquals("alasan", transaksi.getAlasanPembatalan());
        verify(stokService).kembalikanStokDariPembatalan(gerai, produk, 2, "TRX00004");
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

    private TransaksiPenjualan transaksi(
            String id, MetodePembayaran metode, StatusTransaksi status, String anggotaId) {
        TransaksiPenjualan transaksi = new TransaksiPenjualan();
        transaksi.setId(id);
        transaksi.setGerai(gerai());
        transaksi.setMetodePembayaran(metode);
        transaksi.setStatus(status);
        transaksi.setTotal(200L);
        transaksi.setAnggotaId(anggotaId);
        transaksi.setKasirId("kasir-1");
        transaksi.setNamaKasir("Kasir");
        invokeLifecycle(transaksi, "onCreate");
        return transaksi;
    }

    private DetailTransaksi detail(
            String id, TransaksiPenjualan transaksi, Produk produk, int quantity) {
        DetailTransaksi detail = new DetailTransaksi();
        detail.setId(id);
        detail.setTransaksi(transaksi);
        detail.setProduk(produk);
        detail.setNamaProduk(produk.getNama());
        detail.setJumlah(quantity);
        detail.setJenisHarga(DetailTransaksi.JenisHarga.NORMAL);
        detail.setHargaSatuan(100L);
        detail.setSubtotal(100L * quantity);
        return detail;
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
}
