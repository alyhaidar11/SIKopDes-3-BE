package apap.ti._6.sikopdes2406425805be.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import apap.ti._6.sikopdes2406425805be.dto.common.ApiResponse;
import apap.ti._6.sikopdes2406425805be.dto.kontribusi.KontribusiRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.kontribusi.KontribusiResponseDTO;
import apap.ti._6.sikopdes2406425805be.services.KontribusiService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/internal/kontribusi")
public class InternalKontribusiController {

    private final KontribusiService kontribusiService;

    public InternalKontribusiController(KontribusiService kontribusiService) {
        this.kontribusiService = kontribusiService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<List<KontribusiResponseDTO>>> getKontribusi(
            @Valid @RequestBody KontribusiRequestDTO request) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Kontribusi belanja berhasil dihitung",
                kontribusiService.hitungKontribusi(request.tahun(), request.anggotaIds())));
    }
}