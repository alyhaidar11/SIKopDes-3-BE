package apap.ti._6.sikopdes2406425805be.controllers;

import apap.ti._6.sikopdes2406425805be.dto.penjualan.PembatalanPenjualanRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.PenjualanCreateRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.PenjualanDetailResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.PenjualanResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.penjualan.ReturTersediaResponseDTO;
import apap.ti._6.sikopdes2406425805be.dto.statistik.PenjualanStatistikResponseDTO;
import apap.ti._6.sikopdes2406425805be.services.PenjualanService;
import apap.ti._6.sikopdes2406425805be.services.StatistikService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

import apap.ti._6.sikopdes2406425805be.security.RequireRole;
import apap.ti._6.sikopdes2406425805be.security.Role;
import org.springframework.web.bind.annotation.RequestAttribute;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;



@RestController
@RequestMapping("/api/penjualan")
public class PenjualanController {

    private final PenjualanService penjualanService;
    private final StatistikService statistikService;

    public PenjualanController(
            PenjualanService penjualanService,
            StatistikService statistikService) {
        this.penjualanService = penjualanService;
        this.statistikService = statistikService;
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR, Role.ANGGOTA})
    @GetMapping
    public ResponseEntity<List<PenjualanResponseDTO>> getAll(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @RequestParam(required = false) String geraiId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String metodePembayaran,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Long minTotal,
            @RequestParam(required = false) Long maxTotal,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(penjualanService.getAll(
                user.scopeGerai(geraiId),
                user.scopeAnggota(),
                status, metodePembayaran, startDate, endDate, minTotal, maxTotal, search));
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS})
    @GetMapping("/statistik")
    public ResponseEntity<PenjualanStatistikResponseDTO> getStatistik(
            @RequestParam(required = false) String period,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String geraiId) {
        return ResponseEntity.ok(statistikService.getStatistik(period, year, geraiId));
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR, Role.ANGGOTA})
    @GetMapping("/{id}")
    public ResponseEntity<PenjualanDetailResponseDTO> getDetail(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @PathVariable String id) {
        return ResponseEntity.ok(penjualanService.getDetail(id, user));
    }

    @RequireRole({Role.ADMIN, Role.KASIR})
    @PostMapping
    public ResponseEntity<PenjualanDetailResponseDTO> checkout(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @Valid @RequestBody PenjualanCreateRequestDTO request) {
        user.requireGerai(request.getGeraiId());
        return ResponseEntity.status(HttpStatus.CREATED).body(penjualanService.checkout(request, user));
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR})
    @PutMapping("/{id}/batal")
    public ResponseEntity<PenjualanDetailResponseDTO> batal(
            @PathVariable String id,
            @Valid @RequestBody PembatalanPenjualanRequestDTO request) {
        return ResponseEntity.ok(penjualanService.batal(id, request));
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR})
    @GetMapping("/{id}/retur-tersedia")
    public ResponseEntity<ReturTersediaResponseDTO> getReturTersedia(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user,
            @PathVariable String id) {
        return ResponseEntity.ok(penjualanService.getReturTersedia(id, user));
    }
}