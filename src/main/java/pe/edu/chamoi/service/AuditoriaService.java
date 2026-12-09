package pe.edu.chamoi.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.chamoi.dto.request.AuditoriaFiltroDTO;
import pe.edu.chamoi.dto.response.AuditoriaDetalleDTO;
import pe.edu.chamoi.model.Auditoria;
import pe.edu.chamoi.model.Usuario;
import pe.edu.chamoi.repository.AuditoriaRepository;
import pe.edu.chamoi.repository.UsuarioRepository;
import pe.edu.chamoi.repository.specification.AuditoriaSpecification;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuditoriaService {

    private static final Logger logger = LoggerFactory.getLogger(AuditoriaService.class);

    private final AuditoriaRepository auditoriaRepo;
    private final UsuarioRepository usuarioRepo;

    public AuditoriaService(AuditoriaRepository auditoriaRepo, UsuarioRepository usuarioRepo) {
        this.auditoriaRepo = auditoriaRepo;
        this.usuarioRepo = usuarioRepo;
    }

    @Transactional
    public void registrar(Long usuarioId, String accion, String entidad, 
                          Long entidadId, String descripcion, String ip) {
        try {
            Usuario usuario = usuarioId != null 
                ? usuarioRepo.findById(usuarioId).orElse(null) 
                : null;

            Auditoria a = Auditoria.builder()
                .usuario(usuario)
                .accion(accion)
                .entidad(entidad)
                .entidadId(entidadId)
                .descripcion(descripcion)
                .direccionIp(ip)
                .fechaEvento(LocalDateTime.now())
                .build();

            auditoriaRepo.saveAndFlush(a);
        } catch (Exception e) {
            // Se previene estrictamente que una falla de auditoría interrumpa el flujo de negocio principal
            logger.error("Error al registrar evento de auditoría [{}]: {}", accion, e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public Page<Auditoria> listarConFiltrosYPaginacion(AuditoriaFiltroDTO filtro, Pageable pageable) {
        Specification<Auditoria> spec = AuditoriaSpecification.conFiltros(filtro);
        return auditoriaRepo.findAll(spec, pageable);
    }

    @Transactional(readOnly = true)
    public Auditoria buscarPorId(Long id) {
        return auditoriaRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Registro de auditoría no encontrado con ID: " + id));
    }

    @Transactional(readOnly = true)
    public AuditoriaDetalleDTO obtenerDetalle(Long id) {
        Auditoria a = buscarPorId(id);
        return mapearADetalle(a);
    }

    @Transactional(readOnly = true)
    public List<Auditoria> obtenerUltimas(int limite) {
        Pageable pageable = PageRequest.of(0, limite, Sort.by("fechaEvento").descending());
        return auditoriaRepo.findAll(pageable).getContent();
    }

    @Transactional(readOnly = true)
    public List<Auditoria> obtenerUltimasPorUsuario(Long usuarioId, int limite) {
        return auditoriaRepo.findTop5ByUsuarioIdOrderByFechaEventoDesc(usuarioId);
    }

    @Transactional(readOnly = true)
    public long contarTotal() {
        return auditoriaRepo.count();
    }

    @Transactional(readOnly = true)
    public List<String> listarAccionesDisponibles() {
        return auditoriaRepo.findDistinctAcciones();
    }

    @Transactional(readOnly = true)
    public List<String> listarEntidadesDisponibles() {
        return auditoriaRepo.findDistinctEntidades();
    }

    public AuditoriaDetalleDTO mapearADetalle(Auditoria a) {
        if (a == null) {
            return null;
        }

        Long uId = null;
        String uNombre = "Sistema";
        String uCorreo = "sistema@chamoi.pe";
        String uRol = "SISTEMA";

        if (a.getUsuario() != null) {
            uId = a.getUsuario().getId();
            String nombres = a.getUsuario().getNombres() != null ? a.getUsuario().getNombres() : "";
            String apellidos = a.getUsuario().getApellidos() != null ? a.getUsuario().getApellidos() : "";
            uNombre = (nombres + " " + apellidos).trim();
            uCorreo = a.getUsuario().getCorreo();
            if (a.getUsuario().getRol() != null) {
                uRol = a.getUsuario().getRol().getNombre();
            }
        }

        return new AuditoriaDetalleDTO(
                a.getId(),
                uId,
                uNombre,
                uCorreo,
                uRol,
                a.getAccion(),
                a.getEntidad(),
                a.getEntidadId(),
                a.getDescripcion(),
                a.getDireccionIp(),
                a.getFechaEvento()
        );
    }
}
