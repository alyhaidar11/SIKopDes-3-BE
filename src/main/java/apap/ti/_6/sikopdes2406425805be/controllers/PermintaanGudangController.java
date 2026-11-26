package apap.ti._6.sikopdes2406425805be.controllers;

import apap.ti._6.sikopdes2406425805be.dto.common.ApiResponse;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangListResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangPelacakanResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.permintaangudang.PermintaanGudangResponseDTO;
import apap.ti._6.sikopdes2406425805be.exceptions.BadRequestException;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import apap.ti._6.sikopdes2406425805be.security.RequireRole;
import apap.ti._6.sikopdes2406425805be.security.Role;
import apap.ti._6.sikopdes2406425805be.services.PermintaanGudangService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/permintaan-gudang")
public class PermintaanGudangController {

    private final PermintaanGudangService permintaanGudangService;

    public PermintaanGudangController(PermintaanGudangService permintaanGudangService) {
        this.permintaanGudangService = permintaanGudangService;
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR})
    @PostMapping
    public ResponseEntity<PermintaanGudangResponseDTO> ajukan(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @Valid @RequestBody PermintaanGudangCreateRequestDTO request) {
        user.requireGerai(request.geraiId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(permintaanGudangService.ajukan(request, user));
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR})
    @GetMapping
    public ResponseEntity<ApiResponse<List<PermintaanGudangListResponseDTO>>> daftar(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @RequestParam(required = false) String geraiId,
            @RequestParam(required = false) String status) {

        String target = (geraiId == null || geraiId.isBlank()) ? null : geraiId.trim();
        if (target == null) {
            if (user.role() == Role.KASIR) {
                target = user.geraiId();          
            } else {
                throw new BadRequestException("geraiId wajib diisi");
            }
        }
        user.requireGerai(target);               

        return ResponseEntity.ok(ApiResponse.ok(
                "Daftar permintaan ke gudang berhasil diambil",
                permintaanGudangService.daftar(target, status)));
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR})
    @GetMapping("/{nomor}/pelacakan")
    public ResponseEntity<ApiResponse<PermintaanGudangPelacakanResponseDTO>> pelacakan(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @PathVariable String nomor) {
        boolean kasir = user.role() == Role.KASIR;
        return ResponseEntity.ok(ApiResponse.ok(
                "Pelacakan pengiriman berhasil diambil",
                permintaanGudangService.lacak(nomor, kasir ? user.geraiId() : null, kasir)));
    }
}