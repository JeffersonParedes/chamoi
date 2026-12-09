package pe.edu.chamoi.controller.api;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.chamoi.dto.response.EstadisticaAnalisisDTO;
import pe.edu.chamoi.model.enums.TipoActividad;
import pe.edu.chamoi.security.CustomUserDetails;
import pe.edu.chamoi.service.DashboardService;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardApiController {

    private final DashboardService dashboardService;

    public DashboardApiController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/agricultor/evolucion")
    @PreAuthorize("hasRole('AGRICULTOR')")
    public ResponseEntity<EstadisticaAnalisisDTO> evolucionAgricultor(
            @RequestParam(name = "periodo", defaultValue = "30d") String periodo,
            Authentication authentication) {
        Long usuarioId = obtenerUsuarioId(authentication);
        EstadisticaAnalisisDTO dto = dashboardService.obtenerEvolucionAnalisis(usuarioId, TipoActividad.AGRICOLA, periodo);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/agricultor/riesgos")
    @PreAuthorize("hasRole('AGRICULTOR')")
    public ResponseEntity<EstadisticaAnalisisDTO> riesgosAgricultor(Authentication authentication) {
        Long usuarioId = obtenerUsuarioId(authentication);
        EstadisticaAnalisisDTO dto = dashboardService.obtenerDistribucionRiesgos(usuarioId, TipoActividad.AGRICOLA);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/pescador/evolucion")
    @PreAuthorize("hasRole('PESCADOR')")
    public ResponseEntity<EstadisticaAnalisisDTO> evolucionPescador(
            @RequestParam(name = "periodo", defaultValue = "30d") String periodo,
            Authentication authentication) {
        Long usuarioId = obtenerUsuarioId(authentication);
        EstadisticaAnalisisDTO dto = dashboardService.obtenerEvolucionAnalisis(usuarioId, TipoActividad.PESQUERA, periodo);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/pescador/riesgos")
    @PreAuthorize("hasRole('PESCADOR')")
    public ResponseEntity<EstadisticaAnalisisDTO> riesgosPescador(Authentication authentication) {
        Long usuarioId = obtenerUsuarioId(authentication);
        EstadisticaAnalisisDTO dto = dashboardService.obtenerDistribucionRiesgos(usuarioId, TipoActividad.PESQUERA);
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/admin/usuarios")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EstadisticaAnalisisDTO> usuariosAdmin() {
        EstadisticaAnalisisDTO dto = dashboardService.obtenerDistribucionUsuariosAdmin();
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/admin/actividad")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EstadisticaAnalisisDTO> actividadAdmin() {
        EstadisticaAnalisisDTO dto = dashboardService.obtenerDistribucionActividadAdmin();
        return ResponseEntity.ok(dto);
    }

    private Long obtenerUsuarioId(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails userDetails) {
            if (userDetails.getUsuario() != null) {
                return userDetails.getUsuario().getId();
            }
        }
        throw new IllegalStateException("Usuario no autenticado");
    }
}
