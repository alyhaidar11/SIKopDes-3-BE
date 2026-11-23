package apap.ti._6.sikopdes2406425805be.controllers;

import apap.ti._6.sikopdes2406425805be.dto.retur.PengaturanReturResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.retur.PengaturanReturUpdateRequestDTO;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import apap.ti._6.sikopdes2406425805be.security.RequireRole;
import apap.ti._6.sikopdes2406425805be.security.Role;
import apap.ti._6.sikopdes2406425805be.services.PengaturanReturService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR})
public class PengaturanReturController {

    private final PengaturanReturService pengaturanReturService;

    public PengaturanReturController(PengaturanReturService pengaturanReturService) {
        this.pengaturanReturService = pengaturanReturService;
    }

    @GetMapping("/api/pengaturan-retur")
    public ResponseEntity<PengaturanReturResponseDTO> getPengaturan() {
        return ResponseEntity.ok(pengaturanReturService.getPengaturan());
    }

    @PutMapping("/api/pengaturan-retur")
    @RequireRole({Role.ADMIN, Role.PENGURUS})
    public ResponseEntity<PengaturanReturResponseDTO> updatePengaturan(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @Valid @RequestBody PengaturanReturUpdateRequestDTO request) {
        return ResponseEntity.ok(pengaturanReturService.updatePengaturan(request, user.username()));
    }
}