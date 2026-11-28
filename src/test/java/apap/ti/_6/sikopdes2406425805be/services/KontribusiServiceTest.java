package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.MetodeRefund;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.MetodePembayaran;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.StatusTransaksi;
import apap.ti._6.sikopdes2406425805be.repositories.ReturPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.repositories.TransaksiPenjualanRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KontribusiServiceTest {

    @Mock
    private TransaksiPenjualanRepository transaksiPenjualanRepository;
    @Mock
    private ReturPenjualanRepository returPenjualanRepository;
    @InjectMocks
    private KontribusiService service;

    @Test
    void rejectsYearOutsideSupportedRange() {
        assertThrows(BadRequestException.class, () -> service.hitungKontribusi(1999, List.of("A-1")));
        verifyNoInteractions(transaksiPenjualanRepository, returPenjualanRepository);
    }

    @Test
    void returnsEmptyWhenThereAreNoMemberIds() {
        assertEquals(List.of(), service.hitungKontribusi(2025, Arrays.asList(" ", null)));
        verifyNoInteractions(transaksiPenjualanRepository, returPenjualanRepository);
    }

    @Test
    void normalizesMemberIdsAndSubtractsCompletedCashRefunds() {
        when(transaksiPenjualanRepository.sumTotalPerAnggota(
                eq(StatusTransaksi.SELESAI), eq(MetodePembayaran.TUNAI),
                eq(List.of("ANG-1", "ANG-2")), any(), any()))
                .thenReturn(List.<Object[]>of(new Object[]{"ANG-1", 100L}, new Object[]{"ANG-2", 20L}));
        when(returPenjualanRepository.sumRefundPerAnggota(
                eq(StatusRetur.SELESAI), eq(MetodeRefund.TUNAI),
                eq(List.of("ANG-1", "ANG-2")), any(), any()))
                .thenReturn(List.<Object[]>of(new Object[]{"ANG-1", 30L}, new Object[]{"ANG-2", 25L}));

        var result = service.hitungKontribusi(
                2025, Arrays.asList(" ANG-1 ", "ANG-1", "ANG-2", null));

        assertEquals(2, result.size());
        assertEquals("ANG-1", result.get(0).anggotaId());
        assertEquals(70L, result.get(0).total());
        assertEquals(0L, result.get(1).total());
    }
}
