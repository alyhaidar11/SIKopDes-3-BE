package apap.ti._6.sikopdes2406425805be.services;

import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangItemRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangListResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangPelacakanResponseDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.exceptions.ForbiddenException;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PermintaanGudangService {

    private final GeraiService geraiService;
    private final ProdukService produkService;
    private final GudangClient gudangClient;

    public PermintaanGudangService(
            GeraiService geraiService,
            ProdukService produkService,
            GudangClient gudangClient) {
        this.geraiService = geraiService;
        this.produkService = produkService;
        this.gudangClient = gudangClient;
    }

    public PermintaanGudangResponseDTO ajukan(PermintaanGudangCreateRequestDTO request, AuthUser user) {
        String geraiId = request.geraiId().trim();
        String gudangId = request.gudangId().trim();

        List<PermintaanGudangItemRequestDTO> items = request.items().stream()
                .map(i -> new PermintaanGudangItemRequestDTO(i.produkId().trim(), i.jumlahDiminta()))
                .toList();

        Set<String> sudahAda = new HashSet<>();
        for (PermintaanGudangItemRequestDTO item : items) {
            if (!sudahAda.add(item.produkId())) {
                throw new BadRequestException("Produk " + item.produkId() + " duplikat pada items");
            }
        }

        geraiService.getGeraiAktifById(geraiId);
        for (PermintaanGudangItemRequestDTO item : items) {
            produkService.getProdukAktifById(item.produkId());
        }

        String catatan = (request.catatan() == null || request.catatan().isBlank())
                ? null
                : request.catatan().trim();

        return gudangClient.buatPermintaan(gudangId, geraiId, items, catatan, user.username());
    }

    public List<PermintaanGudangListResponseDTO> daftar(String geraiId, String status) {
        geraiService.getGeraiAktifById(geraiId); // 404 bila gerai tidak ada
        String filter = (status == null || status.isBlank()) ? null : status.trim();
        return gudangClient.daftarPermintaan(geraiId, filter);
    }

    public PermintaanGudangPelacakanResponseDTO lacak(String nomor, String batasGerai, boolean dibatasi) {
        String no = nomor.trim();
        if (dibatasi) {
            if (batasGerai == null || batasGerai.isBlank()) {
                throw new ForbiddenException("Akun kasir tidak terhubung ke gerai");
            }
            boolean milikGerai = gudangClient.daftarPermintaan(batasGerai, null).stream()
                    .anyMatch(p -> no.equals(p.nomor()));
            if (!milikGerai) {
                throw new ForbiddenException("Permintaan bukan milik gerai Anda");
            }
        }
        return gudangClient.pelacakan(no);
    }
}