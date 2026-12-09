package pe.edu.chamoi.controller.admin;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import pe.edu.chamoi.dto.response.DashboardAdminDTO;
import pe.edu.chamoi.model.Auditoria;
import pe.edu.chamoi.security.CustomUserDetails;
import pe.edu.chamoi.service.AuditoriaService;
import pe.edu.chamoi.service.DashboardService;

import java.util.List;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final DashboardService dashboardService;
    private final AuditoriaService auditoriaService;

    public AdminDashboardController(DashboardService dashboardService, AuditoriaService auditoriaService) {
        this.dashboardService = dashboardService;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping("/inicio")
    public String inicio(Model model, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            model.addAttribute("usuarioNombre", userDetails.getNombreCompleto());
            model.addAttribute("usuarioRol", userDetails.getRolNombre());
        }

        DashboardAdminDTO kpi = dashboardService.obtenerDashboardAdmin();
        model.addAttribute("kpi", kpi);
        model.addAttribute("totalUsuarios", kpi.getTotalUsuarios());
        model.addAttribute("totalActivos", kpi.getUsuariosActivos());
        model.addAttribute("totalAgricultores", kpi.getTotalAgricultores());
        model.addAttribute("totalPescadores", kpi.getTotalPescadores());
        model.addAttribute("totalAdministradores", kpi.getTotalAdministradores());
        model.addAttribute("totalAnalisis", kpi.getTotalAnalisis());
        model.addAttribute("totalAgricolas", kpi.getTotalAnalisisAgricolas());
        model.addAttribute("totalPesqueros", kpi.getTotalAnalisisPesqueros());
        model.addAttribute("analisisCompletados", kpi.getAnalisisCompletados());
        model.addAttribute("analisisPendientes", kpi.getAnalisisPendientes());
        model.addAttribute("totalAuditorias", auditoriaService.contarTotal());

        List<Auditoria> ultimasAuditorias = auditoriaService.obtenerUltimas(8);
        model.addAttribute("ultimasAuditorias", ultimasAuditorias);

        return "admin/inicio";
    }
}
