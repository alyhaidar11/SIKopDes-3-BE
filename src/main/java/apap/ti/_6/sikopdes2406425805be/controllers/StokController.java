package apap.ti._6.sikopdes2406425805be.controllers;

import apap.ti._6.sikopdes2406425805be.dto.mutasistok.MutasiStokCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.mutasistok.MutasiStokResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.stok.StokGeraiResponseDTO;
import apap.ti._6.sikopdes2406425805be.services.StokService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import apap.ti._6.sikopdes2406425805be.security.RequireRole;
import apap.ti._6.sikopdes2406425805be.security.Role;
import org.springframework.web.bind.annotation.RequestAttribute;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR})
public class StokController {

    private final StokService stokService;

    public StokController(StokService stokService) {
        this.stokService = stokService;
    }

    @GetMapping("/api/stok-gerai")
    public ResponseEntity<List<StokGeraiResponseDTO>> getPersediaan(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @RequestParam(required = false) String geraiId,
            @RequestParam(required = false) String produkId,
            @RequestParam(required = false) String sort) {
        return ResponseEntity.ok(stokService.getPersediaan(user.scopeGerai(geraiId), produkId, sort));
    }

    @GetMapping("/api/mutasi-stok")
    public ResponseEntity<List<MutasiStokResponseDTO>> getRiwayatMutasi(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @RequestParam(required = false) String geraiId,
            @RequestParam(required = false) String produkId,
            @RequestParam(required = false) String jenis,
            @RequestParam(required = false) String sumber,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(
                stokService.getRiwayatMutasi(
                        user.scopeGerai(geraiId), produkId, jenis, sumber, startDate, endDate));
    }

    @PostMapping("/api/mutasi-stok")
    public ResponseEntity<MutasiStokResponseDTO> catatMutasi(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @Valid @RequestBody MutasiStokCreateRequestDTO request) {
        user.requireGerai(request.getGeraiId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(stokService.catatMutasi(request, user.username()));
    }
    }