package pe.edu.chamoi.controller.admin;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import pe.edu.chamoi.dto.request.AuditoriaFiltroDTO;
import pe.edu.chamoi.dto.response.AuditoriaDetalleDTO;
import pe.edu.chamoi.model.Auditoria;
import pe.edu.chamoi.model.Usuario;
import pe.edu.chamoi.repository.UsuarioRepository;
import pe.edu.chamoi.security.CustomUserDetails;
import pe.edu.chamoi.service.AuditoriaService;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/admin/auditoria")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAuditoriaController {

    private final AuditoriaService auditoriaService;
    private final UsuarioRepository usuarioRepo;

    public AdminAuditoriaController(AuditoriaService auditoriaService, UsuarioRepository usuarioRepo) {
        this.auditoriaService = auditoriaService;
        this.usuarioRepo = usuarioRepo;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) String usuario,
            @RequestParam(required = false) String accion,
            @RequestParam(required = false) String entidad,
            @RequestParam(required = false) String fechaInicio,
            @RequestParam(required = false) String fechaFin,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "15") int tamano,
            Model model,
            Authentication auth,
            HttpServletRequest request) {

        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails userDetails) {
            model.addAttribute("usuarioNombre", userDetails.getNombreCompleto());
            model.addAttribute("usuarioRol", userDetails.getRolNombre());
        }

        // Construcción del objeto de filtro
        LocalDate fInicio = null;
        if (fechaInicio != null && !fechaInicio.isBlank()) {
            try {
                fInicio = LocalDate.parse(fechaInicio.trim());
            } catch (Exception ignored) {
            }
        }

        LocalDate fFin = null;
        if (fechaFin != null && !fechaFin.isBlank()) {
            try {
                fFin = LocalDate.parse(fechaFin.trim());
            } catch (Exception ignored) {
            }
        }

        AuditoriaFiltroDTO filtro = new AuditoriaFiltroDTO(
                usuario != null ? usuario.trim() : null,
                accion != null ? accion.trim() : null,
                entidad != null ? entidad.trim() : null,
                fInicio,
                fFin
        );

        Pageable pageable = PageRequest.of(pagina, tamano, Sort.by("fechaEvento").descending());
        Page<Auditoria> paginaAuditoria = auditoriaService.listarConFiltrosYPaginacion(filtro, pageable);

        List<String> accionesDisponibles = auditoriaService.listarAccionesDisponibles();
        List<String> entidadesDisponibles = auditoriaService.listarEntidadesDisponibles();

        model.addAttribute("pagina", paginaAuditoria);
        model.addAttribute("registros", paginaAuditoria.getContent());
        model.addAttribute("usuarioFiltro", usuario != null ? usuario : "");
        model.addAttribute("accionFiltro", accion != null ? accion : "");
        model.addAttribute("entidadFiltro", entidad != null ? entidad : "");
        model.addAttribute("fechaInicioFiltro", fechaInicio != null ? fechaInicio : "");
        model.addAttribute("fechaFinFiltro", fechaFin != null ? fechaFin : "");
        model.addAttribute("accionesDisponibles", accionesDisponibles);
        model.addAttribute("entidadesDisponibles", entidadesDisponibles);
        model.addAttribute("totalEventos", auditoriaService.contarTotal());

        // Registrar la consulta en auditoría de forma segura
        String ip = extraerIp(request);
        if (auth != null) {
            usuarioRepo.findByCorreo(auth.getName()).ifPresent(admin -> {
                auditoriaService.registrar(
                        admin.getId(),
                        "CONSULTA_AUDITORIA",
                        "Auditoria",
                        null,
                        "Admin consultó el registro de auditoría (usuario: " + usuario + ", accion: " + accion + ", entidad: " + entidad + ")",
                        ip
                );
            });
        }

        return "admin/auditoria";
    }

    @GetMapping("/{id}")
    @ResponseBody
    public ResponseEntity<AuditoriaDetalleDTO> obtenerDetalle(@PathVariable Long id,
                                                              Authentication auth,
                                                              HttpServletRequest request) {
        AuditoriaDetalleDTO detalle = auditoriaService.obtenerDetalle(id);

        String ip = extraerIp(request);
        if (auth != null) {
            usuarioRepo.findByCorreo(auth.getName()).ifPresent(admin -> {
                auditoriaService.registrar(
                        admin.getId(),
                        "CONSULTA_DETALLE_AUDITORIA",
                        "Auditoria",
                        id,
                        "Admin consultó el detalle del evento de auditoría ID: " + id,
                        ip
                );
            });
        }

        return ResponseEntity.ok(detalle);
    }

    private String extraerIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        } else if (ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip != null ? ip : "127.0.0.1";
    }
}
