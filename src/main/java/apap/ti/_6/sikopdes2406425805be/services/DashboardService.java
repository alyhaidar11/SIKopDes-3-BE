package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.dashboard.DashboardResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.dashboard.StokTerendahResponseDTO;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.MetodePembayaran;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.StatusTransaksi;
import apap.ti._6.sikopdes2406425805be.repositories.GeraiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.ProdukRepository;
import apap.ti._6.sikopdes2406425805be.repositories.ReturPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.repositories.StokGeraiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.TransaksiPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DashboardService {

    private static final int BATAS_STOK_TERENDAH = 5;

    private final GeraiRepository geraiRepository;
    private final ProdukRepository produkRepository;
    private final GeraiService geraiService;
    private final TransaksiPenjualanRepository transaksiRepository;
    private final ReturPenjualanRepository returRepository;
    private final StokGeraiRepository stokGeraiRepository;

    public DashboardService(
            GeraiRepository geraiRepository,
            ProdukRepository produkRepository,
            GeraiService geraiService,
            TransaksiPenjualanRepository transaksiRepository,
            ReturPenjualanRepository returRepository,
            StokGeraiRepository stokGeraiRepository) {
        this.geraiRepository = geraiRepository;
        this.produkRepository = produkRepository;
        this.geraiService = geraiService;
        this.transaksiRepository = transaksiRepository;
        this.returRepository = returRepository;
        this.stokGeraiRepository = stokGeraiRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponseDTO getDashboard(AuthUser user) {
        final String geraiId = user.scopeGerai(null); // Kasir: gerainya; lainnya: null (semua)

        LocalDate hariIni = LocalDate.now();
        LocalDateTime start = hariIni.withDayOfMonth(1).atStartOfDay();
        LocalDateTime end = start.plusMonths(1);

        long geraiAktif = geraiId == null
                ? geraiRepository.countByStatusAktifTrue()
                : (Boolean.TRUE.equals(geraiService.getGeraiById(geraiId).getStatusAktif()) ? 1L : 0L);
        long produkAktif = produkRepository.countByStatusAktifTrue();

        long jumlahTrx = transaksiRepository.countByPeriode(StatusTransaksi.SELESAI, start, end, geraiId);
        long omzet = transaksiRepository.sumTotalByPeriode(StatusTransaksi.SELESAI, start, end, geraiId);
        long omzetTunai = transaksiRepository.sumTotalByPeriodeAndMetode(
                StatusTransaksi.SELESAI, MetodePembayaran.TUNAI, start, end, geraiId);
        long omzetTempo = transaksiRepository.sumTotalByPeriodeAndMetode(
                StatusTransaksi.SELESAI, MetodePembayaran.TEMPO, start, end, geraiId);

        Object[] retur = returRepository
                .countAndSumByPeriode(StatusRetur.SELESAI, start, end, geraiId).get(0);
        long jumlahRetur = ((Number) retur[0]).longValue();
        long nilaiRetur = ((Number) retur[1]).longValue();
        long returMenunggu = returRepository.countByStatusAndGerai(StatusRetur.MENUNGGU_PERSETUJUAN, geraiId);

        List<StokTerendahResponseDTO> stokTerendah = stokGeraiRepository
                .findStokTerendah(geraiId, PageRequest.of(0, BATAS_STOK_TERENDAH))
                .stream()
                .map(StokTerendahResponseDTO::fromEntity)
                .toList();

        return new DashboardResponseDTO(
                geraiAktif, produkAktif, jumlahTrx, omzet, omzetTunai, omzetTempo,
                jumlahRetur, nilaiRetur, returMenunggu, stokTerendah);
    }
}