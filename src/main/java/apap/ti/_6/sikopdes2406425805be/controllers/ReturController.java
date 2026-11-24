package apap.ti._6.sikopdes2406425805be.controllers;

import apap.ti._6.sikopdes2406425805be.dto.retur.ReturPenolakanRequestDTO;
import apap.ti._6.sikopdes2406425805be.dto.retur.ReturResponseDTO;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import apap.ti._6.sikopdes2406425805be.security.RequireRole;
import apap.ti._6.sikopdes2406425805be.security.Role;
import apap.ti._6.sikopdes2406425805be.services.ReturService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}