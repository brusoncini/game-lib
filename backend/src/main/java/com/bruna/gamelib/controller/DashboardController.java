package com.bruna.gamelib.controller;

import com.bruna.gamelib.dto.DashboardDTO;
import com.bruna.gamelib.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
@RestController
@Tag(name = "Dashboard")
public class DashboardController {
    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/api/dashboard")
    @Operation(summary = "Consultar estatísticas da biblioteca",
            description = "Inclui todos os jogos. Os rankings contam jogos por gênero e plataforma, com desempate alfabético.")
    public DashboardDTO consultar() {
        return dashboard.consultar();
    }
}
