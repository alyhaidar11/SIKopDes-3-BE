package apap.ti._6.sikopdes2406425805be.controllers;

import apap.ti._6.sikopdes2406425805be.dto.dashboard.DashboardResponseDTO;
import apap.ti._6.sikopdes2406425805be.security.AuthUser;
import apap.ti._6.sikopdes2406425805be.security.RequireRole;
import apap.ti._6.sikopdes2406425805be.security.Role;
import apap.ti._6.sikopdes2406425805be.services.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @RequireRole({Role.ADMIN, Role.PENGURUS, Role.KASIR})
    @GetMapping
    public ResponseEntity<DashboardResponseDTO> getDashboard(
            @RequestAttribute(AuthUser.REQUEST_ATTRIBUTE) AuthUser user) {
        return ResponseEntity.ok(dashboardService.getDashboard(user));
    }
}