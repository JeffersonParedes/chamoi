package pe.edu.chamoi.aspect;

import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import pe.edu.chamoi.annotation.Auditable;
import pe.edu.chamoi.model.*;
import pe.edu.chamoi.repository.UsuarioRepository;
import pe.edu.chamoi.security.CustomUserDetails;
import pe.edu.chamoi.service.AuditoriaService;

/**
 * Aspecto AOP para capturar y registrar automáticamente las operaciones marcadas con @Auditable.
 * Garantiza desacoplamiento, manejo de fallos sin interrumpir el flujo de negocio principal,
 * y exclusión estricta de credenciales o información confidencial.
 */
@Aspect
@Component
public class AuditoriaAspect {

    private static final Logger logger = LoggerFactory.getLogger(AuditoriaAspect.class);

    private final AuditoriaService auditoriaService;
    private final UsuarioRepository usuarioRepo;

    public AuditoriaAspect(AuditoriaService auditoriaService, UsuarioRepository usuarioRepo) {
        this.auditoriaService = auditoriaService;
        this.usuarioRepo = usuarioRepo;
    }

    @jakarta.annotation.PostConstruct
    public void init() {
        logger.info(">>> AuditoriaAspect inicializado y activo para captura de eventos AOP <<<");
    }

    @Around("@annotation(auditable)")
    public Object auditar(ProceedingJoinPoint joinPoint, Auditable auditable) throws Throwable {
        logger.info(">>> Interceptando método auditable: {} - Acción: {} <<<", joinPoint.getSignature().toShortString(), auditable.accion());
        Object resultado = null;
        Throwable errorLanzado = null;

        try {
            resultado = joinPoint.proceed();
            return resultado;
        } catch (Throwable t) {
            errorLanzado = t;
            throw t;
        } finally {
            try {
                registrarEvento(joinPoint, auditable, resultado, errorLanzado);
            } catch (Exception ex) {
                // Se garantiza que una falla en auditoría nunca rompa el flujo de negocio
                logger.error("Error al registrar auditoría en aspecto AOP [{}]: {}", auditable.accion(), ex.getMessage());
            }
        }
    }

    private void registrarEvento(ProceedingJoinPoint joinPoint, Auditable auditable, Object resultado, Throwable error) {
        Long usuarioId = resolverUsuarioId(resultado, joinPoint.getArgs());
        String ip = obtenerDireccionIp();
        Long entidadId = resolverEntidadId(resultado, joinPoint.getArgs());

        String accion = auditable.accion();
        String entidad = auditable.entidad();
        String descripcion = construirDescripcion(auditable, resultado, error, joinPoint.getArgs());

        if (error != null) {
            accion = accion + "_ERROR";
        }

        auditoriaService.registrar(usuarioId, accion, entidad, entidadId, descripcion, ip);
    }

    private Long resolverUsuarioId(Object resultado, Object[] args) {
        // 1. Si es un método de servicio donde el primer argumento es el usuarioId
        // (ej: guardarPerfilAgricultor(Long usuarioId, ...), limpiarHistorial(Long usuarioId), etc.)
        if (args != null && args.length > 0 && args[0] instanceof Long id && id > 0) {
            return id;
        }

        // 2. Si es una entidad retornada que contiene o es el usuario
        if (resultado instanceof Usuario u) {
            return u.getId();
        }
        if (resultado instanceof Analisis a && a.getUsuario() != null) {
            return a.getUsuario().getId();
        }
        if (resultado instanceof PerfilAgricultor pa && pa.getUsuario() != null) {
            return pa.getUsuario().getId();
        }
        if (resultado instanceof PerfilPescador pp && pp.getUsuario() != null) {
            return pp.getUsuario().getId();
        }

        // 3. Fallback: Contexto de seguridad autenticado
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            if (auth.getPrincipal() instanceof CustomUserDetails cud && cud.getUsuario() != null) {
                return cud.getUsuario().getId();
            }
            try {
                Usuario u = usuarioRepo.findByCorreo(auth.getName()).orElse(null);
                if (u != null) {
                    return u.getId();
                }
            } catch (Exception ignored) {
            }
        }

        return null;
    }

    private Long resolverEntidadId(Object resultado, Object[] args) {
        if (resultado instanceof Usuario u) {
            return u.getId();
        }
        if (resultado instanceof Analisis a) {
            return a.getId();
        }
        if (resultado instanceof PerfilAgricultor p) {
            return p.getId();
        }
        if (resultado instanceof PerfilPescador p) {
            return p.getId();
        }
        if (resultado instanceof MensajeChat m) {
            return m.getId();
        }
        if (resultado instanceof Alerta a) {
            return a.getId();
        }

        // Si el método recibe un identificador como argumento
        if (args != null && args.length > 0 && args[0] instanceof Long id) {
            return id;
        }

        return null;
    }

    private String construirDescripcion(Auditable auditable, Object resultado, Throwable error, Object[] args) {
        StringBuilder sb = new StringBuilder();

        if (auditable.descripcion() != null && !auditable.descripcion().isBlank()) {
            sb.append(auditable.descripcion().trim());
        } else {
            sb.append("Operación ").append(auditable.accion()).append(" sobre ").append(auditable.entidad());
        }

        if (resultado instanceof Usuario u) {
            sb.append(" (Usuario: ").append(u.getCorreo()).append(", Rol: ")
              .append(u.getRol() != null ? u.getRol().getNombre() : "N/A").append(")");
        } else if (resultado instanceof Analisis a) {
            sb.append(" (Actividad: ").append(a.getTipoActividad()).append(", Estado: ").append(a.getEstado()).append(")");
        }

        if (error != null) {
            sb.append(" - Falla: ").append(error.getMessage());
        }

        return sb.toString();
    }

    private String obtenerDireccionIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest req = attrs.getRequest();
                String ip = req.getHeader("X-Forwarded-For");
                if (ip == null || ip.isBlank() || "unknown".equalsIgnoreCase(ip)) {
                    ip = req.getRemoteAddr();
                } else if (ip.contains(",")) {
                    ip = ip.split(",")[0].trim();
                }
                return ip;
            }
        } catch (Exception ignored) {
        }
        return "127.0.0.1";
    }
}
