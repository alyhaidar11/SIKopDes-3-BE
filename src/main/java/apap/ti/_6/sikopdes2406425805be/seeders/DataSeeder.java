package apap.ti._6.sikopdes2406425805be.seeders;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import apap.ti._6.sikopdes2406425805be.models.Gerai;
import apap.ti._6.sikopdes2406425805be.models.PengaturanRetur;
import apap.ti._6.sikopdes2406425805be.models.Produk;
import apap.ti._6.sikopdes2406425805be.models.StokGerai;
import apap.ti._6.sikopdes2406425805be.repositories.GeraiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.ProdukRepository;
import apap.ti._6.sikopdes2406425805be.repositories.StokGeraiRepository;
import apap.ti._6.sikopdes2406425805be.repositories.PengaturanReturRepository;
import apap.ti._6.sikopdes2406425805be.models.PengaturanRetur;

@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    

    private record GeraiSeed(String id, String kode, String nama, String alamat,
                             double latitude, double longitude) {}

    private record ProdukSeed(String id, String kode, String nama,
                              long hargaNormal, long hargaAnggota) {}

    private static final List<GeraiSeed> GERAI = List.of(
        new GeraiSeed("GRI0001", "GRI-001", "Gerai Margonda",
            "Jl. Margonda Raya, Pondok Cina, Beji, Kota Depok", -6.3690, 106.8325),
        new GeraiSeed("GRI0002", "GRI-002", "Gerai Cibinong",
            "Jl. Tegar Beriman, Pakansari, Cibinong, Kabupaten Bogor", -6.4817, 106.8540),
        new GeraiSeed("GRI0003", "GRI-003", "Gerai Bogor Tengah",
            "Jl. Pajajaran, Bogor Tengah, Kota Bogor", -6.5971, 106.7997)
    );

    private static final List<ProdukSeed> PRODUK = List.of(
        new ProdukSeed("BRG0001", "SMB-001", "Beras Premium 5 kg",     68000, 64000),
        new ProdukSeed("BRG0002", "SMB-002", "Minyak Goreng 1 L",      18000, 16500),
        new ProdukSeed("BRG0003", "SMB-003", "Gula Pasir 1 kg",        17500, 16000),
        new ProdukSeed("BRG0004", "SMB-004", "Telur Ayam 1 kg",        30000, 28000),
        new ProdukSeed("BRG0005", "SMB-005", "Tepung Terigu 1 kg",     13000, 12000),
        new ProdukSeed("BRG0006", "SMB-006", "Mie Instan",              3500,  3200),
        new ProdukSeed("BRG0007", "SMB-007", "Kopi Bubuk 200 g",       15000, 13500),
        new ProdukSeed("BRG0008", "SMB-008", "Garam Beryodium 250 g",   4000,  3500)
    );

    private static final int[][] STOK_AWAL = {
        {120, 80, 95, 60, 70, 200, 45, 150},
        { 90, 60,  5, 40, 55, 180, 30, 100},
        { 75, 50, 70, 25, 40, 160, 20,  -1}
    };

    private static final String STOK_ID_PREFIX = "STK";

    private final GeraiRepository geraiRepository;
    private final ProdukRepository produkRepository;
    private final StokGeraiRepository stokGeraiRepository;
    private final PengaturanReturRepository pengaturanReturRepository;

    public DataSeeder(
            GeraiRepository geraiRepository,
            ProdukRepository produkRepository,
            StokGeraiRepository stokGeraiRepository,
            PengaturanReturRepository pengaturanReturRepository) {

        this.geraiRepository = geraiRepository;
        this.produkRepository = produkRepository;
        this.stokGeraiRepository = stokGeraiRepository;
        this.pengaturanReturRepository = pengaturanReturRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int gerai = seedGerai();
        int produk = seedProduk();
        int stok = seedStok();
        int pengaturanRetur = seedPengaturanRetur();

        if (gerai + produk + stok + pengaturanRetur == 0) {
            log.info("[Seeder KD3] Data sudah ada, seeder dilewati.");
        } else {
            log.info(
                "[Seeder KD3] Selesai: {} gerai, {} produk, {} stok gerai, {} pengaturan retur dibuat.",
                gerai, produk, stok, pengaturanRetur
            );
        }
    }

    private int seedGerai() {
        int dibuat = 0;
        for (GeraiSeed s : GERAI) {
            if (geraiRepository.existsById(s.id()) || geraiRepository.existsByKodeGerai(s.kode())) {
                continue;
            }
            Gerai g = new Gerai();
            g.setId(s.id());
            g.setKodeGerai(s.kode());
            g.setNama(s.nama());
            g.setAlamat(s.alamat());
            g.setLatitude(s.latitude());
            g.setLongitude(s.longitude());
            g.setStatusAktif(true);
            geraiRepository.save(g);
            dibuat++;
        }
        return dibuat;
    }

    private int seedProduk() {
        int dibuat = 0;
        for (ProdukSeed s : PRODUK) {
            if (produkRepository.existsById(s.id()) || produkRepository.existsByKodeProduk(s.kode())) {
                continue;
            }
            Produk p = new Produk();
            p.setId(s.id());
            p.setKodeProduk(s.kode());
            p.setNama(s.nama());
            p.setHargaNormal(s.hargaNormal());
            p.setHargaAnggota(s.hargaAnggota());
            p.setStatusAktif(true);
            produkRepository.save(p);
            dibuat++;
        }
        return dibuat;
    }

    private int seedStok() {
        int next = stokGeraiRepository.findTopByOrderByIdDesc()
                .map(s -> Integer.parseInt(s.getId().substring(STOK_ID_PREFIX.length())))
                .orElse(0) + 1;
        int dibuat = 0;

        for (int i = 0; i < GERAI.size(); i++) {
            for (int j = 0; j < PRODUK.size(); j++) {
                int jumlah = STOK_AWAL[i][j];
                if (jumlah < 0) {
                    continue;
                }
                String geraiId = GERAI.get(i).id();
                String produkId = PRODUK.get(j).id();
                if (stokGeraiRepository.existsByGerai_IdAndProduk_Id(geraiId, produkId)) {
                    continue;
                }
                StokGerai stok = new StokGerai();
                stok.setId(STOK_ID_PREFIX + String.format("%04d", next++));
                stok.setGerai(geraiRepository.findById(geraiId).orElseThrow());
                stok.setProduk(produkRepository.findById(produkId).orElseThrow());
                stok.setJumlah(jumlah);
                stokGeraiRepository.save(stok);
                dibuat++;
            }
        }
        return dibuat;
    }

    private int seedPengaturanRetur() {
        if (pengaturanReturRepository.count() == 0) {
            PengaturanRetur p = new PengaturanRetur();
            p.setDiubahOleh("SISTEM");
            pengaturanReturRepository.save(p);
            return 1;
        }
        return 0;
    }
}