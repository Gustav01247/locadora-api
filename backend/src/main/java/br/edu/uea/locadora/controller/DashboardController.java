package br.edu.uea.locadora.controller;

import br.edu.uea.locadora.dto.DashboardMetricasDTO;
import br.edu.uea.locadora.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Dashboard", description = "Indicadores financeiros e alertas operacionais para a equipe")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "Consultar métricas financeiras e alertas de devolução", description = "Requer perfil ROLE_ADMIN ou ROLE_ATENDENTE.")
    @PreAuthorize("hasAnyRole('ADMIN', 'ATENDENTE')")
    @GetMapping("/metricas")
    public ResponseEntity<DashboardMetricasDTO> obterMetricas() {
        return ResponseEntity.ok(dashboardService.obterMetricas());
    }
}
