package pe.edu.chamoi.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import pe.edu.chamoi.security.CustomUserDetails;
import pe.edu.chamoi.service.AlertaService;

@ControllerAdvice
public class GlobalModelAdvice {

    private final AlertaService alertaService;

    public GlobalModelAdvice(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    @ModelAttribute("totalAlertasNoLeidas")
    public Long totalAlertasNoLeidas(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            if (userDetails.getUsuario() != null) {
                return alertaService.contarAlertasNoLeidas(userDetails.getUsuario().getId());
            }
        }
        return 0L;
    }
}
