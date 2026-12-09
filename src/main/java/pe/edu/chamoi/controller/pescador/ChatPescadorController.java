package pe.edu.chamoi.controller.pescador;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import pe.edu.chamoi.security.CustomUserDetails;

@Controller
@RequestMapping("/pescador/chat")
@PreAuthorize("hasRole('PESCADOR')")
public class ChatPescadorController {

    @GetMapping
    public String verAsistente(Model model, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            model.addAttribute("usuarioNombre", userDetails.getNombreCompleto());
            model.addAttribute("usuarioRol", userDetails.getRolNombre());
        }
        model.addAttribute("titulo", "Asistente Inteligente CHAMOI");
        model.addAttribute("activeNav", "chat");
        model.addAttribute("tipoUsuario", "PESCADOR");
        return "chat/asistente";
    }
}
