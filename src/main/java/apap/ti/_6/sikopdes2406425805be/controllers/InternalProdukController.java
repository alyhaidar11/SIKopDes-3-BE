package apap.ti._6.sikopdes2406425805be.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import apap.ti._6.sikopdes2406425805be.dto.common.ApiResponse;
import apap.ti._6.sikopdes2406425805be.dto.produk.ProdukInternalResponseDTO;
import apap.ti._6.sikopdes2406425805be.services.ProdukService;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;
import apap.ti._6.sikopdes2406425805be.dto.common.BatchIdsRequestDTO;


@RestController
@RequestMapping("/api/internal/produk")
public class InternalProdukController {

    private final ProdukService produkService;

    public InternalProdukController(ProdukService produkService) {
        this.produkService = produkService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProdukInternalResponseDTO>>> getAll(
            @RequestParam(required = false) Boolean aktif) {
        return ResponseEntity.ok(
                ApiResponse.ok("Daftar produk berhasil diambil", produkService.getAllInternal(aktif)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProdukInternalResponseDTO>> getDetail(@PathVariable String id) {
        return ResponseEntity.ok(
                ApiResponse.ok("Detail produk berhasil diambil", produkService.getDetailInternal(id)));
    }

    @PostMapping("/batch")
    public ResponseEntity<ApiResponse<List<ProdukInternalResponseDTO>>> getBatch(
            @Valid @RequestBody BatchIdsRequestDTO request) {
        return ResponseEntity.ok(
                ApiResponse.ok("Daftar produk berhasil diambil", produkService.getBatchInternal(request.ids())));
    }
}