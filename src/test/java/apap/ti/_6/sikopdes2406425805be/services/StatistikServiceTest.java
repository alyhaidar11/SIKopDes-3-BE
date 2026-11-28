package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.models.Gerai;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.MetodePembayaran;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.StatusTransaksi;
import apap.ti._6.sikopdes2406425805be.repositories.DetailReturRepository;
import apap.ti._6.sikopdes2406425805be.repositories.DetailTransaksiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.ReturPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.repositories.TransaksiPenjualanRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class StatistikServiceTest {

    @Mock
    private TransaksiPenjualanRepository transaksiPenjualanRepository;
    @Mock
    private DetailTransaksiRepository detailTransaksiRepository;
    @Mock
    private ReturPenjualanRepository returPenjualanRepository;
    @Mock
    private DetailReturRepository detailReturRepository;
    @Mock
    private GeraiService geraiService;
    @InjectMocks
    private StatistikService service;

    @Test
    void rejectsUnknownPeriodBeforeQueryingRepositories() {
        assertThrows(BadRequestException.class, () -> service.getStatistik("TAHUNAN", 2025, null));
        verifyNoInteractions(transaksiPenjualanRepository, detailTransaksiRepository,
                returPenjualanRepository, detailReturRepository, geraiService);
    }

    @Test
    void buildsQuarterlyTotalsAndResolvesGeraiFilter() {
        Gerai gerai = new Gerai();
        gerai.setId("GRI0001");
        when(geraiService.getGeraiById("GRI0001")).thenReturn(gerai);
        when(detailTransaksiRepository.findProdukTerlaris(
                eq(StatusTransaksi.SELESAI), any(), any(), eq("GRI0001"), any()))
                .thenReturn(List.<Object[]>of(new Object[]{"BRG0001", "Beras", 8L}));
        when(transaksiPenjualanRepository.sumTotalPerBulanAndMetode(
                eq(StatusTransaksi.SELESAI), eq(MetodePembayaran.TUNAI),
                any(), any(), eq("GRI0001")))
                .thenReturn(List.<Object[]>of(new Object[]{1, 100L}, new Object[]{4, 50L}));
        when(transaksiPenjualanRepository.sumTotalPerBulanAndMetode(
                eq(StatusTransaksi.SELESAI), eq(MetodePembayaran.TEMPO),
                any(), any(), eq("GRI0001")))
                .thenReturn(List.<Object[]>of(new Object[]{2, 40L}));
        when(returPenjualanRepository.sumTotalRefundPerBulan(
                eq(StatusRetur.SELESAI), any(), any(), eq("GRI0001")))
                .thenReturn(List.<Object[]>of(new Object[]{1, 10L}));

        var result = service.getStatistik(" triwulanan ", 2025, " GRI0001 ");

        assertEquals(4, result.getOmzetPeriode().size());
        assertEquals("Triwulan 1", result.getOmzetPeriode().get(0).getPeriode());
        assertEquals(100L, result.getOmzetPeriode().get(0).getOmzetTunai());
        assertEquals(40L, result.getOmzetPeriode().get(0).getOmzetTempo());
        assertEquals(10L, result.getOmzetPeriode().get(0).getNilaiRetur());
        assertEquals(8L, result.getProdukTerlaris().getTotalUnitTerjual());
    }

    @Test
    void rejectsUnsupportedYearBeforeAccessingStore() {
        assertThrows(BadRequestException.class, () -> service.getStatistik("BULANAN", 2101, "GRI0001"));
        verifyNoInteractions(geraiService);
    }
}
