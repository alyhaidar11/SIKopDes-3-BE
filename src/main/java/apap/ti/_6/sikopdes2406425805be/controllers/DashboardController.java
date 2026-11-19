package apap.ti._6.sikopdes2406425805be.controllers;

import apap.ti._6.sikopdes2406425805be.dto.dashboard.DashboardResponseDTO;
import apap.ti._6.sikopdes2406425805be.services.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import apap.ti._6.sikopdes2406425805be.security.RequireRole;
import apap.ti._6.sikopdes2406425805be.security.Role;

@RestController
@RequestMapping("/api/dashboard")
@RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR})
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ResponseEntity<DashboardResponseDTO> getDashboard() {
        return ResponseEntity.ok(dashboardService.getDashboard());
    }
}