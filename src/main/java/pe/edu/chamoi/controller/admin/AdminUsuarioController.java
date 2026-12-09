package pe.edu.chamoi.controller.admin;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import pe.edu.chamoi.model.Analisis;
import pe.edu.chamoi.model.Auditoria;
import pe.edu.chamoi.model.Usuario;
import pe.edu.chamoi.model.enums.NivelRiesgo;
import pe.edu.chamoi.model.enums.TipoActividad;
import pe.edu.chamoi.repository.AnalisisRepository;
import pe.edu.chamoi.repository.PerfilAgricultorRepository;
import pe.edu.chamoi.repository.PerfilPescadorRepository;
import pe.edu.chamoi.repository.UsuarioRepository;
import pe.edu.chamoi.security.CustomUserDetails;
import pe.edu.chamoi.service.AuditoriaService;
import pe.edu.chamoi.service.UsuarioService;

import java.util.List;

@Controller
@RequestMapping("/admin/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUsuarioController {

    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepo;
    private final PerfilAgricultorRepository perfilAgricultorRepo;
    private final PerfilPescadorRepository perfilPescadorRepo;
    private final AnalisisRepository analisisRepo;
    private final AuditoriaService auditoriaService;

    public AdminUsuarioController(UsuarioService usuarioService,
                                  UsuarioRepository usuarioRepo,
                                  PerfilAgricultorRepository perfilAgricultorRepo,
                                  PerfilPescadorRepository perfilPescadorRepo,
                                  AnalisisRepository analisisRepo,
                                  AuditoriaService auditoriaService) {
        this.usuarioService = usuarioService;
        this.usuarioRepo = usuarioRepo;
        this.perfilAgricultorRepo = perfilAgricultorRepo;
        this.perfilPescadorRepo = perfilPescadorRepo;
        this.analisisRepo = analisisRepo;
        this.auditoriaService = auditoriaService;
    }

    @GetMapping
    public String listar(
            @RequestParam(required = false) String rol,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) String busqueda,
            @RequestParam(defaultValue = "0") int pagina,
            Model model,
            Authentication auth,
            HttpServletRequest request) {
        
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails userDetails) {
            model.addAttribute("usuarioNombre", userDetails.getNombreCompleto());
            model.addAttribute("usuarioRol", userDetails.getRolNombre());
        }

        Page<Usuario> paginaUsuarios = usuarioService.listarConFiltrosYPaginacion(
            rol, estado, busqueda, pagina, 10);
        
        model.addAttribute("pagina", paginaUsuarios);
        model.addAttribute("usuarios", paginaUsuarios.getContent());
        model.addAttribute("rolFiltro", rol != null ? rol : "");
        model.addAttribute("estadoFiltro", estado != null ? estado : "");
        model.addAttribute("busquedaFiltro", busqueda != null ? busqueda : "");
        model.addAttribute("stats", usuarioService.contarPorRolYEstado());
        
        // Registrar consulta en auditoría
        String ip = extraerIp(request);
        if (auth != null) {
            usuarioRepo.findByCorreo(auth.getName()).ifPresent(admin -> {
                auditoriaService.registrar(
                    admin.getId(),
                    "CONSULTA_USUARIOS",
                    "Usuario",
                    null,
                    "Admin consultó la lista de usuarios (filtros: rol=" + rol + ", estado=" + estado + ", busqueda=" + busqueda + ")",
                    ip
                );
            });
        }
        
        return "admin/usuarios";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Long id, Model model, Authentication auth, HttpServletRequest request) {
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails userDetails) {
            model.addAttribute("usuarioNombre", userDetails.getNombreCompleto());
            model.addAttribute("usuarioRol", userDetails.getRolNombre());
        }

        Usuario usuario = usuarioService.buscarPorId(id);
        model.addAttribute("usuario", usuario);
        
        // Si es agricultor, traer su perfil sectorial
        if (usuario.getRol() != null && "AGRICULTOR".equalsIgnoreCase(usuario.getRol().getNombre())) {
            perfilAgricultorRepo.findByUsuarioId(id).ifPresent(p -> 
                model.addAttribute("perfilAgricultor", p));
            
            long totalAnalisis = analisisRepo.countByUsuarioIdAndTipoActividad(id, TipoActividad.AGRICOLA);
            long riesgoAlto = analisisRepo.countByUsuarioIdAndTipoActividadAndRiesgo(id, TipoActividad.AGRICOLA, NivelRiesgo.ALTO);
            long riesgoMedio = analisisRepo.countByUsuarioIdAndTipoActividadAndRiesgo(id, TipoActividad.AGRICOLA, NivelRiesgo.MEDIO);
            long riesgoBajo = analisisRepo.countByUsuarioIdAndTipoActividadAndRiesgo(id, TipoActividad.AGRICOLA, NivelRiesgo.BAJO);

            model.addAttribute("totalAnalisisUsuario", totalAnalisis);
            model.addAttribute("riesgoAltoUsuario", riesgoAlto);
            model.addAttribute("riesgoMedioUsuario", riesgoMedio);
            model.addAttribute("riesgoBajoUsuario", riesgoBajo);
        }
        // Si es pescador, traer su perfil sectorial
        if (usuario.getRol() != null && "PESCADOR".equalsIgnoreCase(usuario.getRol().getNombre())) {
            perfilPescadorRepo.findByUsuarioId(id).ifPresent(p -> 
                model.addAttribute("perfilPescador", p));

            long totalAnalisis = analisisRepo.countByUsuarioIdAndTipoActividad(id, TipoActividad.PESQUERA);
            long riesgoAlto = analisisRepo.countByUsuarioIdAndTipoActividadAndRiesgo(id, TipoActividad.PESQUERA, NivelRiesgo.ALTO);
            long riesgoMedio = analisisRepo.countByUsuarioIdAndTipoActividadAndRiesgo(id, TipoActividad.PESQUERA, NivelRiesgo.MEDIO);
            long riesgoBajo = analisisRepo.countByUsuarioIdAndTipoActividadAndRiesgo(id, TipoActividad.PESQUERA, NivelRiesgo.BAJO);

            model.addAttribute("totalAnalisisUsuario", totalAnalisis);
            model.addAttribute("riesgoAltoUsuario", riesgoAlto);
            model.addAttribute("riesgoMedioUsuario", riesgoMedio);
            model.addAttribute("riesgoBajoUsuario", riesgoBajo);
        }

        // Historial de análisis recientes (últimos 5)
        List<Analisis> analisisRecientes = analisisRepo.findTop5ByUsuarioIdOrderByFechaSolicitudDesc(id);
        model.addAttribute("analisisRecientes", analisisRecientes);

        // Historial de auditoría reciente para este usuario (últimos 5 eventos)
        List<Auditoria> auditoriasRecientes = auditoriaService.obtenerUltimasPorUsuario(id, 5);
        model.addAttribute("auditoriasRecientes", auditoriasRecientes);
        
        // Registrar consulta en auditoría
        String ip = extraerIp(request);
        if (auth != null) {
            usuarioRepo.findByCorreo(auth.getName()).ifPresent(admin -> {
                auditoriaService.registrar(
                    admin.getId(),
                    "CONSULTA_DETALLE_USUARIO",
                    "Usuario",
                    id,
                    "Admin consultó el detalle del usuario " + usuario.getCorreo(),
                    ip
                );
            });
        }
        
        return "admin/usuario-detalle";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Long id,
                                @RequestParam(required = false, defaultValue = "detalle") String origen,
                                RedirectAttributes redirectAttributes) {
        Usuario usuarioActualizado = usuarioService.cambiarEstado(id);
        redirectAttributes.addFlashAttribute("mensajeExito",
                "El estado del usuario " + usuarioActualizado.getCorreo() + " ha sido cambiado a: " + usuarioActualizado.getEstado());

        if ("lista".equalsIgnoreCase(origen)) {
            return "redirect:/admin/usuarios";
        }
        return "redirect:/admin/usuarios/" + id;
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
