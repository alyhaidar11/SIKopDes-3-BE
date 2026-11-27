package apap.ti._6.sikopdes2406425805be.controllers;

import apap.ti._6.sikopdes2406425805be.dto.retur.ReturPenolakanRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturResponseDTO;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import apap.ti._6.sikopdes2406425805be.security.RequireRole;
import apap.ti._6.sikopdes2406425805be.security.Role;
import apap.ti._6.sikopdes2406425805be.services.ReturService;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import apap.ti._6.sikopdes2406425805be.dto.retur.LaporanReturProdukResponseDTO;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.LocalDate;
import java.util.List;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturListResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturDetailResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturCreateRequestDTO;

@RestController
@RequestMapping("/api/retur")
public class ReturController {

    private final ReturService returService;

    public ReturController(ReturService returService) {
        this.returService = returService;
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS})
    @PutMapping("/{id}/tolak")
    public ResponseEntity<ReturResponseDTO> tolak(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @PathVariable String id,
            @Valid @RequestBody ReturPenolakanRequestDTO request) {
        return ResponseEntity.ok(returService.tolak(id, request, user));
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS})
    @GetMapping("/laporan")
    public ResponseEntity<List<LaporanReturProdukResponseDTO>> laporan(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String geraiId) {
        return ResponseEntity.ok(returService.laporan(startDate, endDate, geraiId));
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR, Role.ANGGOTA})
    @GetMapping
    public ResponseEntity<List<ReturListResponseDTO>> getAll(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @RequestParam(required = false) String geraiId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String metodeRefund,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(returService.getAll(
                user.scopeGerai(geraiId),
                user.scopeAnggota(),
                status, metodeRefund, startDate, endDate, search));
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR, Role.ANGGOTA})
    @GetMapping("/{id}")
    public ResponseEntity<ReturDetailResponseDTO> getDetail(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @PathVariable String id) {
        return ResponseEntity.ok(returService.getDetail(id, user));
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR})
    @PostMapping
    public ResponseEntity<ReturResponseDTO> buat(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @Valid @RequestBody ReturCreateRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(returService.buat(request, user));
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS})
    @PutMapping("/{id}/setujui")
    public ResponseEntity<ReturResponseDTO> setujui(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @PathVariable String id) {
        return ResponseEntity.ok(returService.setujui(id, user));
    }
}