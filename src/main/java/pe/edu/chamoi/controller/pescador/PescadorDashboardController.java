package pe.edu.chamoi.controller.pescador;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import pe.edu.chamoi.dto.response.DashboardPescadorDTO;
import pe.edu.chamoi.model.Analisis;
import pe.edu.chamoi.model.enums.TipoActividad;
import pe.edu.chamoi.repository.AnalisisRepository;
import pe.edu.chamoi.security.CustomUserDetails;
import pe.edu.chamoi.service.DashboardService;

import java.util.List;

@Controller
@RequestMapping("/pescador")
@PreAuthorize("hasRole('PESCADOR')")
public class PescadorDashboardController {

    private final DashboardService dashboardService;
    private final AnalisisRepository analisisRepository;

    public PescadorDashboardController(DashboardService dashboardService, AnalisisRepository analisisRepository) {
        this.dashboardService = dashboardService;
        this.analisisRepository = analisisRepository;
    }

    @GetMapping("/inicio")
    public String inicio(Model model, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            Long usuarioId = userDetails.getUsuario().getId();
            String nombre = userDetails.getNombreCompleto();

            DashboardPescadorDTO kpi = dashboardService.obtenerDashboardPescador(usuarioId);
            List<Analisis> ultimosAnalisis = analisisRepository.findTop10ByUsuarioIdAndTipoActividadOrderByFechaSolicitudDesc(
                    usuarioId, TipoActividad.PESQUERA);

            model.addAttribute("usuarioNombre", nombre);
            model.addAttribute("usuarioRol", userDetails.getRolNombre());
            model.addAttribute("kpi", kpi);
            model.addAttribute("perfilCompleto", kpi.isPerfilCompleto());
            model.addAttribute("totalAnalisis", kpi.getTotalAnalisis());
            model.addAttribute("riesgoAlto", kpi.getRiesgoAlto());
            model.addAttribute("riesgoMedio", kpi.getRiesgoMedio());
            model.addAttribute("riesgoBajo", kpi.getRiesgoBajo());
            model.addAttribute("ultimosAnalisis", ultimosAnalisis);
        }

        return "pescador/inicio";
    }
}
