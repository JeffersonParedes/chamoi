package pe.edu.chamoi.controller.agricultor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.chamoi.dto.response.AlertaDTO;
import pe.edu.chamoi.security.CustomUserDetails;
import pe.edu.chamoi.service.AlertaService;

import java.util.List;

@Controller
@RequestMapping("/agricultor/alertas")
@PreAuthorize("hasRole('AGRICULTOR')")
public class AgricultorAlertaController {

    private final AlertaService alertaService;

    public AgricultorAlertaController(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    @GetMapping
    public String listarAlertas(Model model, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            Long usuarioId = userDetails.getUsuario().getId();
            List<AlertaDTO> alertas = alertaService.obtenerAlertasUsuario(usuarioId);
            long noLeidas = alertaService.contarAlertasNoLeidas(usuarioId);

            model.addAttribute("usuarioNombre", userDetails.getNombreCompleto());
            model.addAttribute("usuarioRol", userDetails.getRolNombre());
            model.addAttribute("alertas", alertas);
            model.addAttribute("totalAlertasNoLeidas", noLeidas);
        }
        return "agricultor/alertas";
    }

    @PostMapping("/{id}/leer")
    public String marcarComoLeida(@PathVariable("id") Long id,
                                  Authentication authentication,
                                  RedirectAttributes redirectAttributes) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            Long usuarioId = userDetails.getUsuario().getId();
            try {
                alertaService.marcarComoLeida(id, usuarioId);
                redirectAttributes.addFlashAttribute("mensajeExito", "Alerta marcada como leída exitosamente.");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("mensajeError", e.getMessage());
            }
        }
        return "redirect:/agricultor/alertas";
    }
}
