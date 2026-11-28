package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.models.Gerai;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.MetodePembayaran;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.StatusTransaksi;
import apap.ti._6.sikopdes2406425805be.repositories.GeraiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.ProdukRepository;
import apap.ti._6.sikopdes2406425805be.repositories.ReturPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.repositories.StokGeraiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.TransaksiPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import apap.ti._6.sikopdes2406425805be.security.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private GeraiRepository geraiRepository;
    @Mock
    private ProdukRepository produkRepository;
    @Mock
    private GeraiService geraiService;
    @Mock
    private TransaksiPenjualanRepository transaksiRepository;
    @Mock
    private ReturPenjualanRepository returRepository;
    @Mock
    private StokGeraiRepository stokGeraiRepository;
    @InjectMocks
    private DashboardService service;

    @Test
    void scopesDashboardQueriesToCashiersStore() {
        Gerai gerai = new Gerai();
        gerai.setStatusAktif(true);
        when(geraiService.getGeraiById("GRI0001")).thenReturn(gerai);
        when(returRepository.countAndSumByPeriode(
                eq(StatusRetur.SELESAI), any(), any(), eq("GRI0001")))
                .thenReturn(List.<Object[]>of(new Object[]{2L, 300L}));
        when(stokGeraiRepository.findStokTerendah(eq("GRI0001"), any(PageRequest.class)))
                .thenReturn(List.of());

        var response = service.getDashboard(
                new AuthUser("1", "kasir", "Kasir", Role.KASIR, null, "GRI0001", null));

        assertEquals(1L, response.jumlahGeraiAktif());
        assertEquals(2L, response.jumlahRetur());
        assertEquals(300L, response.totalNilaiRetur());
        verify(transaksiRepository).countByPeriode(
                eq(StatusTransaksi.SELESAI), any(), any(), eq("GRI0001"));
        verify(transaksiRepository).sumTotalByPeriodeAndMetode(
                eq(StatusTransaksi.SELESAI), eq(MetodePembayaran.TUNAI),
                any(), any(), eq("GRI0001"));
    }
}
