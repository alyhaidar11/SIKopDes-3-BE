package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.statistik.OmzetPeriodeResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.statistik.PenjualanStatistikResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.statistik.ProdukTerlarisResponseDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.models.ReturPenjualan.StatusRetur;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.MetodePembayaran;
import apap.ti._6.sikopdes2406425805be.models.TransaksiPenjualan.StatusTransaksi;
import apap.ti._6.sikopdes2406425805be.repositories.DetailReturRepository;
import apap.ti._6.sikopdes2406425805be.repositories.DetailTransaksiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.ReturPenjualanRepository;
import apap.ti._6.sikopdes2406425805be.repositories.TransaksiPenjualanRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class StatistikService {

    private static final int MIN_YEAR = 2000;
    private static final int MAX_YEAR = 2100;
    private static final int TOP_LIMIT = 5;
    private static final String[] NAMA_BULAN = {
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    };

    private final TransaksiPenjualanRepository transaksiPenjualanRepository;
    private final DetailTransaksiRepository detailTransaksiRepository;
    private final ReturPenjualanRepository returPenjualanRepository;
    private final DetailReturRepository detailReturRepository;
    private final GeraiService geraiService;

    public StatistikService(
            TransaksiPenjualanRepository transaksiPenjualanRepository,
            DetailTransaksiRepository detailTransaksiRepository,
            ReturPenjualanRepository returPenjualanRepository,
            DetailReturRepository detailReturRepository,
            GeraiService geraiService) {
        this.transaksiPenjualanRepository = transaksiPenjualanRepository;
        this.detailTransaksiRepository = detailTransaksiRepository;
        this.returPenjualanRepository = returPenjualanRepository;
        this.detailReturRepository = detailReturRepository;
        this.geraiService = geraiService;
    }

    @Transactional(readOnly = true)
    public PenjualanStatistikResponseDTO getStatistik(String period, Integer year, String geraiId) {
        boolean bulanan = parsePeriod(period);
        int tahun = resolveYear(year);
        String geraiFilter = resolveGeraiId(geraiId);

        LocalDateTime start = LocalDate.of(tahun, 1, 1).atStartOfDay();
        LocalDateTime end = LocalDate.of(tahun + 1, 1, 1).atStartOfDay();
        StatusTransaksi status = StatusTransaksi.SELESAI;
        StatusRetur statusRetur = StatusRetur.SELESAI;

        long jumlahTransaksi = transaksiPenjualanRepository.countByPeriode(status, start, end, geraiFilter);
        long totalOmzet = transaksiPenjualanRepository.sumTotalByPeriode(status, start, end, geraiFilter);
        long omzetTunai = transaksiPenjualanRepository.sumTotalByPeriodeAndMetode(
                status, MetodePembayaran.TUNAI, start, end, geraiFilter);
        long omzetTempo = transaksiPenjualanRepository.sumTotalByPeriodeAndMetode(
                status, MetodePembayaran.TEMPO, start, end, geraiFilter);
        long totalUnit = detailTransaksiRepository.sumJumlahByPeriode(status, start, end, geraiFilter);

        long totalNilaiRetur = returPenjualanRepository.sumTotalRefundByPeriode(
                statusRetur, start, end, geraiFilter);
        long totalUnitDiretur = detailReturRepository.sumJumlahByPeriode(
                statusRetur, start, end, geraiFilter);
        long omzetBersih = totalOmzet - totalNilaiRetur;

        List<ProdukTerlarisResponseDTO> limaProdukTerlaris = detailTransaksiRepository
                .findProdukTerlaris(status, start, end, geraiFilter, PageRequest.of(0, TOP_LIMIT))
                .stream()
                .map(row -> new ProdukTerlarisResponseDTO(
                        (String) row[0],
                        (String) row[1],
                        ((Number) row[2]).longValue()))
                .toList();

        ProdukTerlarisResponseDTO produkTerlaris =
                limaProdukTerlaris.isEmpty() ? null : limaProdukTerlaris.get(0);

        long[] tunaiPerBulan = new long[12];
        for (Object[] row : transaksiPenjualanRepository.sumTotalPerBulanAndMetode(
                status, MetodePembayaran.TUNAI, start, end, geraiFilter)) {
            tunaiPerBulan[((Number) row[0]).intValue() - 1] = ((Number) row[1]).longValue();
        }

        long[] tempoPerBulan = new long[12];
        for (Object[] row : transaksiPenjualanRepository.sumTotalPerBulanAndMetode(
                status, MetodePembayaran.TEMPO, start, end, geraiFilter)) {
            tempoPerBulan[((Number) row[0]).intValue() - 1] = ((Number) row[1]).longValue();
        }

        long[] returPerBulan = new long[12];
        for (Object[] row : returPenjualanRepository.sumTotalRefundPerBulan(
                statusRetur, start, end, geraiFilter)) {
            returPerBulan[((Number) row[0]).intValue() - 1] = ((Number) row[1]).longValue();
        }

        return new PenjualanStatistikResponseDTO(
                jumlahTransaksi,
                totalOmzet,
                omzetTunai,
                omzetTempo,
                totalUnit,
                totalNilaiRetur,
                totalUnitDiretur,
                omzetBersih,
                produkTerlaris,
                limaProdukTerlaris,
                buildPeriode(bulanan, tunaiPerBulan, tempoPerBulan, returPerBulan));
    }

    private List<OmzetPeriodeResponseDTO> buildPeriode(
            boolean bulanan, long[] tunaiPerBulan, long[] tempoPerBulan, long[] returPerBulan) {
        int jumlahPeriode = bulanan ? 12 : 4;
        int bulanPerPeriode = bulanan ? 1 : 3;

        List<OmzetPeriodeResponseDTO> hasil = new ArrayList<>();
        for (int p = 0; p < jumlahPeriode; p++) {
            long tunai = 0L;
            long tempo = 0L;
            long retur = 0L;
            for (int b = p * bulanPerPeriode; b < (p + 1) * bulanPerPeriode; b++) {
                tunai += tunaiPerBulan[b];
                tempo += tempoPerBulan[b];
                retur += returPerBulan[b];
            }
            String label = bulanan ? NAMA_BULAN[p] : "Triwulan " + (p + 1);
            hasil.add(new OmzetPeriodeResponseDTO(label, p + 1, tunai, tempo, retur));
        }
        return hasil;
    }

    private boolean parsePeriod(String period) {
        if (period == null || period.isBlank()) {
            return true;
        }
        return switch (period.trim().toUpperCase(Locale.ROOT)) {
            case "BULANAN" -> true;
            case "TRIWULANAN" -> false;
            default -> throw new BadRequestException(
                    "Period tidak valid: " + period + ". Gunakan BULANAN atau TRIWULANAN");
        };
    }

    private int resolveYear(Integer year) {
        if (year == null) {
            return Year.now().getValue();
        }
        if (year < MIN_YEAR || year > MAX_YEAR) {
            throw new BadRequestException(
                    "Year tidak valid: " + year + ". Gunakan tahun antara " + MIN_YEAR + " dan " + MAX_YEAR);
        }
        return year;
    }

    private String resolveGeraiId(String geraiId) {
        if (geraiId == null || geraiId.isBlank()) {
            return null;
        }
        return geraiService.getGeraiById(geraiId.trim()).getId();
    }
}