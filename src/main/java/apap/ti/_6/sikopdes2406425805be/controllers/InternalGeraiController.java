package apap.ti._6.sikopdes2406425805be.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import apap.ti._6.sikopdes2406425805be.dto.common.ApiResponse;
import apap.ti._6.sikopdes2406425805be.dto.gerai.GeraiInternalResponseDTO;
import apap.ti._6.sikopdes2406425805be.services.GeraiService;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;
import apap.ti._6.sikopdes2406425805be.dto.common.BatchIdsRequestDTO;



@RestController
@RequestMapping("/api/internal/gerai")
public class InternalGeraiController {

    private final GeraiService geraiService;

    public InternalGeraiController(GeraiService geraiService) {
        this.geraiService = geraiService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<GeraiInternalResponseDTO>>> getAll(
            @RequestParam(required = false) Boolean aktif) {
        return ResponseEntity.ok(
                ApiResponse.ok("Daftar gerai berhasil diambil", geraiService.getAllInternal(aktif)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<GeraiInternalResponseDTO>> getDetail(@PathVariable String id) {
        return ResponseEntity.ok(
                ApiResponse.ok("Detail gerai berhasil diambil", geraiService.getDetailInternal(id)));
    }

    @PostMapping("/batch")
    public ResponseEntity<ApiResponse<List<GeraiInternalResponseDTO>>> getBatch(
            @Valid @RequestBody BatchIdsRequestDTO request) {
        return ResponseEntity.ok(
                ApiResponse.ok("Daftar gerai berhasil diambil", geraiService.getBatchInternal(request.ids())));
    }
}