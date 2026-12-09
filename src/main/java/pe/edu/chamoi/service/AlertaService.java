package pe.edu.chamoi.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.chamoi.dto.response.AlertaDTO;
import pe.edu.chamoi.model.Alerta;
import pe.edu.chamoi.model.Analisis;
import pe.edu.chamoi.model.enums.NivelAlerta;
import pe.edu.chamoi.model.enums.NivelRiesgo;
import pe.edu.chamoi.model.enums.TipoActividad;
import pe.edu.chamoi.model.enums.TipoAlerta;
import pe.edu.chamoi.repository.AlertaRepository;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class AlertaService {

    private static final Logger log = LoggerFactory.getLogger(AlertaService.class);

    private final AlertaRepository alertaRepository;
    private final pe.edu.chamoi.repository.ResultadoAnalisisRepository resultadoAnalisisRepository;

    public AlertaService(AlertaRepository alertaRepository,
                         pe.edu.chamoi.repository.ResultadoAnalisisRepository resultadoAnalisisRepository) {
        this.alertaRepository = alertaRepository;
        this.resultadoAnalisisRepository = resultadoAnalisisRepository;
    }

    /**
     * Genera automáticamente una alerta si el análisis tiene NivelRiesgo.ALTO.
     * Evita duplicados verificando si ya existe una alerta para dicho análisis.
     */
    public void generarAlertaRiesgoAlto(Analisis a) {
        if (a == null) {
            return;
        }

        pe.edu.chamoi.model.ResultadoAnalisis res = a.getResultadoAnalisis();
        if (res == null && a.getId() != null) {
            res = resultadoAnalisisRepository.findByAnalisisId(a.getId()).orElse(null);
        }

        if (res == null || res.getNivelRiesgo() != NivelRiesgo.ALTO) {
            return;
        }

        if (a.getId() != null && alertaRepository.existsByAnalisisId(a.getId())) {
            log.info("Ya existe una alerta para el análisis ID: {}", a.getId());
            return;
        }

        TipoAlerta tipoAlerta = (a.getTipoActividad() == TipoActividad.AGRICOLA) 
                ? TipoAlerta.CLIMA 
                : TipoAlerta.MAREA;

        String titulo;
        String mensaje;

        if (a.getTipoActividad() == TipoActividad.AGRICOLA) {
            titulo = "Riesgo alto detectado";
            mensaje = "Tu último análisis agrícola ha identificado condiciones de riesgo alto. Revisa los resultados y las recomendaciones generadas por CHAMOI.";
        } else {
            titulo = "Riesgo alto detectado en análisis pesquero";
            mensaje = "Tu último análisis pesquero ha identificado condiciones de riesgo alto. Consulta el resultado y las recomendaciones correspondientes.";
        }

        Alerta alerta = new Alerta();
        alerta.setUsuario(a.getUsuario());
        alerta.setTipo(tipoAlerta);
        alerta.setTitulo(titulo);
        alerta.setMensaje(mensaje);
        alerta.setNivel(NivelAlerta.CRITICO);
        alerta.setLeida(false);
        alerta.setAnalisis(a);
        alerta.setFechaEvento(LocalDateTime.now());

        alertaRepository.save(alerta);
        log.info("Alerta generada con éxito para usuario ID {} y análisis ID {}", 
                a.getUsuario() != null ? a.getUsuario().getId() : null, a.getId());
    }

    /**
     * Obtiene todas las alertas de un usuario ordenadas por fecha descendente.
     */
    @Transactional(readOnly = true)
    public List<AlertaDTO> obtenerAlertasUsuario(Long usuarioId) {
        if (usuarioId == null) {
            return Collections.emptyList();
        }

        List<Alerta> alertas = alertaRepository.findByUsuarioIdOrderByFechaEventoDesc(usuarioId);
        return alertas.stream().map(this::convertirADTO).collect(Collectors.toList());
    }

    /**
     * Cuenta cuántas alertas no leídas tiene un usuario.
     */
    @Transactional(readOnly = true)
    public long contarAlertasNoLeidas(Long usuarioId) {
        if (usuarioId == null) {
            return 0L;
        }
        return alertaRepository.countByUsuarioIdAndLeidaFalse(usuarioId);
    }

    /**
     * Marca una alerta como leída verificando estrictamente la pertenencia al usuario.
     */
    public void marcarComoLeida(Long alertaId, Long usuarioId) {
        if (alertaId == null || usuarioId == null) {
            throw new IllegalArgumentException("Identificadores de alerta y usuario son obligatorios");
        }

        Alerta alerta = alertaRepository.findByIdAndUsuarioId(alertaId, usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Alerta no encontrada o no pertenece al usuario autenticado"));

        alerta.setLeida(true);
        alertaRepository.save(alerta);
        log.info("Alerta ID {} marcada como leída por usuario ID {}", alertaId, usuarioId);
    }

    private AlertaDTO convertirADTO(Alerta alerta) {
        return new AlertaDTO(
                alerta.getId(),
                alerta.getTitulo(),
                alerta.getMensaje(),
                alerta.getNivel() != null ? alerta.getNivel().name() : NivelAlerta.INFO.name(),
                alerta.getTipo() != null ? alerta.getTipo().name() : TipoAlerta.SISTEMA.name(),
                alerta.getLeida() != null ? alerta.getLeida() : false,
                alerta.getFechaEvento(),
                alerta.getAnalisis() != null ? alerta.getAnalisis().getId() : null
        );
    }
}
