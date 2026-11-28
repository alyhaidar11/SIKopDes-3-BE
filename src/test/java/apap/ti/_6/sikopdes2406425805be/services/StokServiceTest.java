package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.exceptions.InsufficientStockException;
import apap.ti._6.sikopdes2406425805be.models.Gerai;
import apap.ti._6.sikopdes2406425805be.models.MutasiStok;
import apap.ti._6.sikopdes2406425805be.models.Produk;
import apap.ti._6.sikopdes2406425805be.models.StokGerai;
import apap.ti._6.sikopdes2406425805be.dto.mutasistok.MutasiStokCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.mutasistok.PenerimaanStokRequestDTO;
import apap.ti._6.sikopdes2406425805be.repositories.MutasiStokRepository;
import apap.ti._6.sikopdes2406425805be.repositories.StokGeraiRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class StokServiceTest {

    @Mock
    private StokGeraiRepository stokGeraiRepository;
    @Mock
    private MutasiStokRepository mutasiStokRepository;
    @Mock
    private GeraiService geraiService;
    @Mock
    private ProdukService produkService;
    @InjectMocks
    private StokService service;

    @Test
    void rejectsUnsupportedPersediaanSortBeforeQuerying() {
        assertThrows(BadRequestException.class, () -> service.getPersediaan(null, null, "TERBARU"));
        verifyNoInteractions(stokGeraiRepository);
    }

    @Test
    void acceptsOtherSupportedStockSortsAndRejectsInvalidMutationFilters() {
        when(stokGeraiRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());
        when(mutasiStokRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());

        assertEquals(List.of(), service.getPersediaan(null, null, "jumlah_desc"));
        assertEquals(List.of(), service.getPersediaan(null, null, "produk_asc"));
        assertEquals(List.of(), service.getRiwayatMutasi(
                null, null, null, null, null, null));
        assertThrows(BadRequestException.class, () -> service.getRiwayatMutasi(
                null, null, "unknown", null, null, null));
        assertThrows(BadRequestException.class, () -> service.getRiwayatMutasi(
                null, null, null, "unknown", null, null));
    }

    @Test
    void rejectsReversedMutationDateRangeBeforeQuerying() {
        assertThrows(BadRequestException.class, () -> service.getRiwayatMutasi(
                null, null, null, null,
                java.time.LocalDate.of(2025, 2, 1), java.time.LocalDate.of(2025, 1, 1)));
        verifyNoInteractions(mutasiStokRepository);
    }

    @Test
    void evaluatesStockAndMutationSpecificationsAndReturnsMappedRows() {
        when(stokGeraiRepository.findAll(any(Specification.class), any(Sort.class))).thenAnswer(invocation -> {
            SpecificationTestSupport.evaluate(invocation.getArgument(0));
            return List.of();
        });
        when(mutasiStokRepository.findAll(any(Specification.class), any(Sort.class))).thenAnswer(invocation -> {
            SpecificationTestSupport.evaluate(invocation.getArgument(0));
            return List.of();
        });

        assertEquals(List.of(), service.getPersediaan(" GRI0001 ", " BRG0001 ", "PRODUK_DESC"));
        assertEquals(List.of(), service.getRiwayatMutasi(
                " GRI0001 ", " BRG0001 ", "masuk", "manual",
                java.time.LocalDate.of(2025, 1, 1), java.time.LocalDate.of(2025, 1, 31)));
    }

    @Test
    void manualStockInCreatesAStockRecordAndMutationWithSequentialIds() {
        Gerai gerai = gerai(true);
        Produk produk = produk(true);
        when(geraiService.getGeraiAktifById("GRI0001")).thenReturn(gerai);
        when(produkService.getProdukAktifById("BRG0001")).thenReturn(produk);
        when(stokGeraiRepository.findWithLockByGerai_IdAndProduk_Id("GRI0001", "BRG0001"))
                .thenReturn(Optional.empty());
        when(stokGeraiRepository.findTopByOrderByIdDesc()).thenReturn(Optional.of(stok(
                gerai, produk, 0, "STK0004")));
        MutasiStok previousMutation = new MutasiStok();
        previousMutation.setId("MTS0012");
        when(mutasiStokRepository.findTopByOrderByIdDesc()).thenReturn(Optional.of(previousMutation));
        when(stokGeraiRepository.save(any(StokGerai.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mutasiStokRepository.save(any(MutasiStok.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.catatMutasi(
                new MutasiStokCreateRequestDTO(MutasiStok.JenisMutasi.MASUK,
                        "GRI0001", "BRG0001", 5, null, null), "operator");

        assertEquals("MTS0013", result.getId());
        assertEquals(5, result.getStokSesudah());
        verify(stokGeraiRepository).save(argThat(saved -> "STK0005".equals(saved.getId())));
        verify(mutasiStokRepository).save(any(MutasiStok.class));
    }

    @Test
    void manualStockOutReducesExistingStockAndRejectsInsufficientBalance() {
        Gerai gerai = gerai(true);
        Produk produk = produk(true);
        StokGerai stok = stok(gerai, produk, 7);
        when(geraiService.getGeraiById("GRI0001")).thenReturn(gerai);
        when(produkService.getProdukById("BRG0001")).thenReturn(produk);
        when(stokGeraiRepository.findWithLockByGerai_IdAndProduk_Id("GRI0001", "BRG0001"))
                .thenReturn(Optional.of(stok));
        when(mutasiStokRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(stokGeraiRepository.save(stok)).thenReturn(stok);
        when(mutasiStokRepository.save(any(MutasiStok.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.catatMutasi(
                new MutasiStokCreateRequestDTO(MutasiStok.JenisMutasi.KELUAR,
                        "GRI0001", "BRG0001", 3, null, "rusak"), "operator");

        assertEquals(4, stok.getJumlah());
        assertEquals(4, result.getStokSesudah());
        assertThrows(InsufficientStockException.class, () -> service.catatMutasi(
                new MutasiStokCreateRequestDTO(MutasiStok.JenisMutasi.KELUAR,
                        "GRI0001", "BRG0001", 8, null, "rusak"), "operator"));
    }

    @Test
    void manualAdjustmentSetsPhysicalBalanceAndRejectsUnchangedBalance() {
        Gerai gerai = gerai(true);
        Produk produk = produk(true);
        StokGerai stok = stok(gerai, produk, 7);
        when(geraiService.getGeraiById("GRI0001")).thenReturn(gerai);
        when(produkService.getProdukById("BRG0001")).thenReturn(produk);
        when(stokGeraiRepository.findWithLockByGerai_IdAndProduk_Id("GRI0001", "BRG0001"))
                .thenReturn(Optional.of(stok));
        when(mutasiStokRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(stokGeraiRepository.save(stok)).thenReturn(stok);
        when(mutasiStokRepository.save(any(MutasiStok.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.catatMutasi(
                new MutasiStokCreateRequestDTO(MutasiStok.JenisMutasi.PENYESUAIAN,
                        "GRI0001", "BRG0001", null, 4, "stok fisik"), "operator");

        assertEquals(4, result.getStokSesudah());
        assertThrows(BadRequestException.class, () -> service.catatMutasi(
                new MutasiStokCreateRequestDTO(MutasiStok.JenisMutasi.PENYESUAIAN,
                        "GRI0001", "BRG0001", null, 4, "stok fisik"), "operator"));
    }

    @Test
    void adjustmentRejectsMissingQuantityAndRequiredDescription() {
        assertThrows(BadRequestException.class, () -> service.catatMutasi(
                new MutasiStokCreateRequestDTO(MutasiStok.JenisMutasi.MASUK,
                        "GRI0001", "BRG0001", 0, null, null), "operator"));
        assertThrows(BadRequestException.class, () -> service.catatMutasi(
                new MutasiStokCreateRequestDTO(MutasiStok.JenisMutasi.KELUAR,
                        "GRI0001", "BRG0001", 1, null, "  "), "operator"));
        assertThrows(BadRequestException.class, () -> service.catatMutasi(
                new MutasiStokCreateRequestDTO(MutasiStok.JenisMutasi.PENYESUAIAN,
                        "GRI0001", "BRG0001", null, null, "cek"), "operator"));
        assertThrows(BadRequestException.class, () -> service.catatMutasi(
                new MutasiStokCreateRequestDTO(MutasiStok.JenisMutasi.PENYESUAIAN,
                        "GRI0001", "BRG0001", null, 3, null), "operator"));
    }

    @Test
    void stockOutWithoutRecordAndRaisingInactiveStockAreRejected() {
        Gerai activeGerai = gerai(true);
        Produk activeProduk = produk(true);
        when(geraiService.getGeraiById("GRI0001")).thenReturn(activeGerai);
        when(produkService.getProdukById("BRG0001")).thenReturn(activeProduk);
        when(stokGeraiRepository.findWithLockByGerai_IdAndProduk_Id("GRI0001", "BRG0001"))
                .thenReturn(Optional.empty());

        assertThrows(InsufficientStockException.class, () -> service.catatMutasi(
                new MutasiStokCreateRequestDTO(MutasiStok.JenisMutasi.KELUAR,
                        "GRI0001", "BRG0001", 1, null, "rusak"), "operator"));

        Gerai inactiveGerai = gerai(false);
        when(geraiService.getGeraiById("GRI0001")).thenReturn(inactiveGerai);
        assertThrows(apap.ti._6.sikopdes2406425805be.exceptions.ResourceNotFoundException.class,
                () -> service.catatMutasi(new MutasiStokCreateRequestDTO(
                        MutasiStok.JenisMutasi.PENYESUAIAN,
                        "GRI0001", "BRG0001", null, 2, "hitung ulang"), "operator"));
    }

    @Test
    void validatesAvailabilityAndRestoresStockForSaleCancellation() {
        Gerai gerai = gerai(true);
        Produk produk = produk(true);
        StokGerai stok = stok(gerai, produk, 6);
        when(stokGeraiRepository.findByGerai_IdAndProduk_Id("GRI0001", "BRG0001"))
                .thenReturn(Optional.of(stok));
        when(stokGeraiRepository.findWithLockByGerai_IdAndProduk_Id("GRI0001", "BRG0001"))
                .thenReturn(Optional.of(stok));
        when(mutasiStokRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(stokGeraiRepository.save(stok)).thenReturn(stok);
        when(mutasiStokRepository.save(any(MutasiStok.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.validasiStokTersedia(gerai, produk, 5);
        assertThrows(InsufficientStockException.class, () -> service.validasiStokTersedia(gerai, produk, 7));
        service.kurangiStokUntukPenjualan(gerai, produk, 2, "TRX00001");
        assertEquals(4, stok.getJumlah());
        service.kembalikanStokDariPembatalan(gerai, produk, 2, "TRX00001");
        assertEquals(6, stok.getJumlah());
    }

    @Test
    void acceptsAReceiptWithNoItemsWithoutLoadingRelatedEntities() {
        when(mutasiStokRepository.findByReferensiIdAndSumber(
                "SHIP-1", MutasiStok.SumberMutasi.PENGIRIMAN_GUDANG)).thenReturn(List.of());
        when(geraiService.getGeraiAktifById("GRI0001")).thenReturn(gerai(true));

        var result = service.catatPenerimaanGudang(
                new PenerimaanStokRequestDTO("GRI0001", " SHIP-1 ", null, List.of()));

        assertEquals(true, result.baru());
        assertEquals(List.of(), result.mutasi());
        verify(geraiService).getGeraiAktifById("GRI0001");
        verifyNoInteractions(produkService, stokGeraiRepository);
    }

    @Test
    void recordsWarehouseReceiptAndReturnsMutationDetails() {
        Gerai gerai = gerai(true);
        Produk produk = produk(true);
        when(mutasiStokRepository.findByReferensiIdAndSumber(
                "SHIP-2", MutasiStok.SumberMutasi.PENGIRIMAN_GUDANG))
                .thenReturn(List.of(), List.of());
        when(geraiService.getGeraiAktifById("GRI0001")).thenReturn(gerai);
        when(produkService.getProdukAktifById("BRG0001")).thenReturn(produk);
        when(stokGeraiRepository.findWithLockByGerai_IdAndProduk_Id("GRI0001", "BRG0001"))
                .thenReturn(Optional.empty());
        when(stokGeraiRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(mutasiStokRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(stokGeraiRepository.save(any(StokGerai.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mutasiStokRepository.save(any(MutasiStok.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.catatPenerimaanGudang(new PenerimaanStokRequestDTO(
                " GRI0001 ", " SHIP-2 ", " masuk gudang ",
                List.of(new PenerimaanStokRequestDTO.ItemDTO(" BRG0001 ", 4))));

        assertEquals(true, result.baru());
        assertEquals(1, result.mutasi().size());
        assertEquals("SHIP-2", result.mutasi().get(0).referensiId());
        assertEquals(MutasiStok.SumberMutasi.PENGIRIMAN_GUDANG, result.mutasi().get(0).sumber());
        assertEquals("SISTEM", result.mutasi().get(0).dicatatOleh());
    }

    @Test
    void rejectsDuplicateItemsAndReturnsAlreadyRecordedReceipt() {
        var duplicateRequest = new PenerimaanStokRequestDTO(
                "GRI0001", "SHIP-3", null,
                List.of(new PenerimaanStokRequestDTO.ItemDTO("BRG0001", 1),
                        new PenerimaanStokRequestDTO.ItemDTO(" BRG0001 ", 2)));
        assertThrows(BadRequestException.class, () -> service.catatPenerimaanGudang(duplicateRequest));

        MutasiStok old = new MutasiStok();
        old.setId("MTS0001");
        old.setGerai(gerai(true));
        old.setProduk(produk(true));
        old.setJenis(MutasiStok.JenisMutasi.MASUK);
        old.setJumlah(3);
        old.setStokSebelum(0);
        old.setStokSesudah(3);
        old.setSumber(MutasiStok.SumberMutasi.PENGIRIMAN_GUDANG);
        old.setReferensiId("SHIP-4");
        when(mutasiStokRepository.findByReferensiIdAndSumber(
                "SHIP-4", MutasiStok.SumberMutasi.PENGIRIMAN_GUDANG)).thenReturn(List.of(old));

        var result = service.catatPenerimaanGudang(new PenerimaanStokRequestDTO(
                "GRI0001", "SHIP-4", null, List.of(new PenerimaanStokRequestDTO.ItemDTO("BRG0001", 3))));

        assertEquals(false, result.baru());
        assertEquals("MTS0001", result.mutasi().get(0).id());
        verifyNoInteractions(geraiService, produkService, stokGeraiRepository);
    }

    @Test
    void returAddsUnitsBackToStock() {
        Gerai gerai = gerai(true);
        Produk produk = produk(true);
        when(stokGeraiRepository.findWithLockByGerai_IdAndProduk_Id("GRI0001", "BRG0001"))
                .thenReturn(Optional.empty());
        when(stokGeraiRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(mutasiStokRepository.findTopByOrderByIdDesc()).thenReturn(Optional.empty());
        when(stokGeraiRepository.save(any(StokGerai.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mutasiStokRepository.save(any(MutasiStok.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.tambahStokDariRetur(gerai, produk, 2, "RTR00001");

        verify(stokGeraiRepository).save(argThat(saved -> saved.getJumlah() == 2));
        verify(mutasiStokRepository).save(argThat(saved ->
                saved.getSumber() == MutasiStok.SumberMutasi.RETUR_PENJUALAN
                        && "RTR00001".equals(saved.getReferensiId())));
    }

    private Gerai gerai(boolean active) {
        Gerai gerai = new Gerai();
        gerai.setId("GRI0001");
        gerai.setKodeGerai("TOKO-1");
        gerai.setNama("Toko Satu");
        gerai.setStatusAktif(active);
        return gerai;
    }

    private Produk produk(boolean active) {
        Produk produk = new Produk();
        produk.setId("BRG0001");
        produk.setKodeProduk("BERAS");
        produk.setNama("Beras");
        produk.setStatusAktif(active);
        return produk;
    }

    private StokGerai stok(Gerai gerai, Produk produk, int jumlah) {
        return stok(gerai, produk, jumlah, "STK0001");
    }

    private StokGerai stok(Gerai gerai, Produk produk, int jumlah, String id) {
        StokGerai stok = new StokGerai();
        stok.setId(id);
        stok.setGerai(gerai);
        stok.setProduk(produk);
        stok.setJumlah(jumlah);
        return stok;
    }
}
