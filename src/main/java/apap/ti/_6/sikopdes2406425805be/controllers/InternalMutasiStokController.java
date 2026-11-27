package apap.ti._6.sikopdes2406425805be.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import apap.ti._6.sikopdes2406425805be.dto.common.ApiResponse;
import apap.ti._6.sikopdes2406425805be.dto.mutasistok.PenerimaanStokRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.mutasistok.PenerimaanStokResponseDTO;
import apap.ti._6.sikopdes2406425805be.services.StokService;
import jakarta.validation.Valid;
import java.util.List;



@RestController
@RequestMapping("/api/internal/mutasi-stok")
public class InternalMutasiStokController {

    private final StokService stokService;

    public InternalMutasiStokController(StokService stokService) {
        this.stokService = stokService;
    }

    @PostMapping("/penerimaan")
    public ResponseEntity<ApiResponse<List<PenerimaanStokResponseDTO>>> penerimaan(
            @Valid @RequestBody PenerimaanStokRequestDTO request) {
        StokService.PenerimaanResult hasil = stokService.catatPenerimaanGudang(request);

        if (hasil.baru()) {
            return ResponseEntity.status(HttpStatus.CREATED).body(
                    ApiResponse.created("Penerimaan barang berhasil dicatat", hasil.mutasi()));
        }
        return ResponseEntity.ok(
                ApiResponse.ok("Penerimaan sudah pernah diproses sebelumnya", hasil.mutasi()));
    }
}