package apap.ti._6.sikopdes2406425805be.controllers;

import apap.ti._6.sikopdes2406425805be.dto.anggota.AnggotaRefDTO;
import apap.ti._6.sikopdes2406425805be.dto.common.ApiResponse;
import apap.ti._6.sikopdes2406425805be.security.RequireRole;
import apap.ti._6.sikopdes2406425805be.security.Role;
import apap.ti._6.sikopdes2406425805be.services.KeanggotaClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/anggota")
@RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR})
public class AnggotaController {

    private final KeanggotaClient keanggotaClient;

    public AnggotaController(KeanggotaClient keanggotaClient) {
        this.keanggotaClient = keanggotaClient;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AnggotaRefDTO>>> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean aktif) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Daftar anggota berhasil diambil",
                keanggotaClient.cari(search, aktif)));
    }
}
