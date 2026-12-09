package pe.edu.chamoi.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.chamoi.dto.response.*;
import pe.edu.chamoi.model.Analisis;
import pe.edu.chamoi.model.enums.EstadoAnalisis;
import pe.edu.chamoi.model.enums.EstadoUsuario;
import pe.edu.chamoi.model.enums.NivelRiesgo;
import pe.edu.chamoi.model.enums.TipoActividad;
import pe.edu.chamoi.repository.AnalisisRepository;
import pe.edu.chamoi.repository.UsuarioRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final AnalisisRepository analisisRepository;
    private final UsuarioRepository usuarioRepository;
    private final PerfilService perfilService;
    private final AlertaService alertaService;

    public DashboardService(AnalisisRepository analisisRepository,
                            UsuarioRepository usuarioRepository,
                            PerfilService perfilService,
                            AlertaService alertaService) {
        this.analisisRepository = analisisRepository;
        this.usuarioRepository = usuarioRepository;
        this.perfilService = perfilService;
        this.alertaService = alertaService;
    }

    public DashboardAgricultorDTO obtenerDashboardAgricultor(Long usuarioId) {
        long totalAnalisis = analisisRepository.countByUsuarioIdAndTipoActividad(usuarioId, TipoActividad.AGRICOLA);
        long riesgoAlto = analisisRepository.countByUsuarioIdAndTipoActividadAndRiesgo(usuarioId, TipoActividad.AGRICOLA, NivelRiesgo.ALTO);
        long riesgoMedio = analisisRepository.countByUsuarioIdAndTipoActividadAndRiesgo(usuarioId, TipoActividad.AGRICOLA, NivelRiesgo.MEDIO);
        long riesgoBajo = analisisRepository.countByUsuarioIdAndTipoActividadAndRiesgo(usuarioId, TipoActividad.AGRICOLA, NivelRiesgo.BAJO);
        boolean perfilCompleto = perfilService.perfilEstaCompleto(usuarioId, "AGRICULTOR");
        long alertasNoLeidas = alertaService.contarAlertasNoLeidas(usuarioId);

        return new DashboardAgricultorDTO(totalAnalisis, riesgoAlto, riesgoMedio, riesgoBajo, perfilCompleto, alertasNoLeidas);
    }

    public DashboardPescadorDTO obtenerDashboardPescador(Long usuarioId) {
        long totalAnalisis = analisisRepository.countByUsuarioIdAndTipoActividad(usuarioId, TipoActividad.PESQUERA);
        long riesgoAlto = analisisRepository.countByUsuarioIdAndTipoActividadAndRiesgo(usuarioId, TipoActividad.PESQUERA, NivelRiesgo.ALTO);
        long riesgoMedio = analisisRepository.countByUsuarioIdAndTipoActividadAndRiesgo(usuarioId, TipoActividad.PESQUERA, NivelRiesgo.MEDIO);
        long riesgoBajo = analisisRepository.countByUsuarioIdAndTipoActividadAndRiesgo(usuarioId, TipoActividad.PESQUERA, NivelRiesgo.BAJO);
        boolean perfilCompleto = perfilService.perfilEstaCompleto(usuarioId, "PESCADOR");
        long alertasNoLeidas = alertaService.contarAlertasNoLeidas(usuarioId);

        return new DashboardPescadorDTO(totalAnalisis, riesgoAlto, riesgoMedio, riesgoBajo, perfilCompleto, alertasNoLeidas);
    }

    public DashboardAdminDTO obtenerDashboardAdmin() {
        long totalUsuarios = usuarioRepository.count();
        long usuariosActivos = usuarioRepository.countByEstado(EstadoUsuario.ACTIVO);
        long totalAgricultores = usuarioRepository.countByRolNombre("AGRICULTOR");
        long totalPescadores = usuarioRepository.countByRolNombre("PESCADOR");
        long totalAdministradores = usuarioRepository.countByRolNombre("ADMIN");

        long totalAnalisis = analisisRepository.count();
        long totalAgricolas = analisisRepository.countByTipoActividad(TipoActividad.AGRICOLA);
        long totalPesqueros = analisisRepository.countByTipoActividad(TipoActividad.PESQUERA);
        long completados = analisisRepository.countByEstadoIn(List.of(EstadoAnalisis.COMPLETADO));
        long pendientes = analisisRepository.countByEstadoIn(List.of(EstadoAnalisis.SOLICITADO, EstadoAnalisis.PROCESANDO));

        return new DashboardAdminDTO(
                totalUsuarios,
                usuariosActivos,
                totalAgricultores,
                totalPescadores,
                totalAdministradores,
                totalAnalisis,
                totalAgricolas,
                totalPesqueros,
                completados,
                pendientes
        );
    }

    public EstadisticaAnalisisDTO obtenerEvolucionAnalisis(Long usuarioId, TipoActividad tipoActividad, String periodo) {
        if (periodo == null || periodo.isBlank()) {
            periodo = "30d";
        }

        List<String> labels = new ArrayList<>();
        List<Long> valores = new ArrayList<>();
        LocalDateTime desde;

        if ("7d".equalsIgnoreCase(periodo)) {
            desde = LocalDate.now().minusDays(6).atStartOfDay();
            List<Analisis> analisisList = analisisRepository.findEvolucionByUsuarioAndTipo(usuarioId, tipoActividad, desde);
            
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM");
            for (int i = 6; i >= 0; i--) {
                LocalDate date = LocalDate.now().minusDays(i);
                labels.add(date.format(formatter));
                long count = analisisList.stream()
                        .filter(a -> a.getFechaSolicitud() != null && a.getFechaSolicitud().toLocalDate().isEqual(date))
                        .count();
                valores.add(count);
            }
        } else if ("12m".equalsIgnoreCase(periodo)) {
            YearMonth startMonth = YearMonth.now().minusMonths(11);
            desde = startMonth.atDay(1).atStartOfDay();
            List<Analisis> analisisList = analisisRepository.findEvolucionByUsuarioAndTipo(usuarioId, tipoActividad, desde);

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.of("es", "PE"));
            for (int i = 11; i >= 0; i--) {
                YearMonth ym = YearMonth.now().minusMonths(i);
                labels.add(ym.format(formatter));
                long count = analisisList.stream()
                        .filter(a -> a.getFechaSolicitud() != null && YearMonth.from(a.getFechaSolicitud()).equals(ym))
                        .count();
                valores.add(count);
            }
        } else { // 30d por defecto
            desde = LocalDate.now().minusDays(29).atStartOfDay();
            List<Analisis> analisisList = analisisRepository.findEvolucionByUsuarioAndTipo(usuarioId, tipoActividad, desde);

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM");
            for (int i = 29; i >= 0; i--) {
                LocalDate date = LocalDate.now().minusDays(i);
                labels.add(date.format(formatter));
                long count = analisisList.stream()
                        .filter(a -> a.getFechaSolicitud() != null && a.getFechaSolicitud().toLocalDate().isEqual(date))
                        .count();
                valores.add(count);
            }
        }

        return new EstadisticaAnalisisDTO("Evolución de Análisis (" + periodo + ")", labels, valores);
    }

    public EstadisticaAnalisisDTO obtenerDistribucionRiesgos(Long usuarioId, TipoActividad tipoActividad) {
        long bajo = analisisRepository.countByUsuarioIdAndTipoActividadAndRiesgo(usuarioId, tipoActividad, NivelRiesgo.BAJO);
        long medio = analisisRepository.countByUsuarioIdAndTipoActividadAndRiesgo(usuarioId, tipoActividad, NivelRiesgo.MEDIO);
        long alto = analisisRepository.countByUsuarioIdAndTipoActividadAndRiesgo(usuarioId, tipoActividad, NivelRiesgo.ALTO);

        List<String> labels = List.of("Riesgo Bajo", "Riesgo Medio", "Riesgo Alto");
        List<Long> valores = List.of(bajo, medio, alto);
        List<Double> porcentajes = new ArrayList<>();

        long total = bajo + medio + alto;
        if (total > 0) {
            porcentajes.add(Math.round((bajo * 100.0 / total) * 10.0) / 10.0);
            porcentajes.add(Math.round((medio * 100.0 / total) * 10.0) / 10.0);
            porcentajes.add(Math.round((alto * 100.0 / total) * 10.0) / 10.0);
        } else {
            porcentajes = List.of(0.0, 0.0, 0.0);
        }

        return new EstadisticaAnalisisDTO("Distribución de Riesgos", labels, valores, porcentajes);
    }

    public EstadisticaAnalisisDTO obtenerDistribucionUsuariosAdmin() {
        long admins = usuarioRepository.countByRolNombre("ADMIN");
        long agricultores = usuarioRepository.countByRolNombre("AGRICULTOR");
        long pescadores = usuarioRepository.countByRolNombre("PESCADOR");

        List<String> labels = List.of("Administradores", "Agricultores", "Pescadores");
        List<Long> valores = List.of(admins, agricultores, pescadores);
        List<Double> porcentajes = new ArrayList<>();

        long total = admins + agricultores + pescadores;
        if (total > 0) {
            porcentajes.add(Math.round((admins * 100.0 / total) * 10.0) / 10.0);
            porcentajes.add(Math.round((agricultores * 100.0 / total) * 10.0) / 10.0);
            porcentajes.add(Math.round((pescadores * 100.0 / total) * 10.0) / 10.0);
        } else {
            porcentajes = List.of(0.0, 0.0, 0.0);
        }

        return new EstadisticaAnalisisDTO("Distribución de Usuarios", labels, valores, porcentajes);
    }

    public EstadisticaAnalisisDTO obtenerDistribucionActividadAdmin() {
        long agricolas = analisisRepository.countByTipoActividad(TipoActividad.AGRICOLA);
        long pesqueros = analisisRepository.countByTipoActividad(TipoActividad.PESQUERA);

        List<String> labels = List.of("Agrícolas", "Pesqueros");
        List<Long> valores = List.of(agricolas, pesqueros);
        List<Double> porcentajes = new ArrayList<>();

        long total = agricolas + pesqueros;
        if (total > 0) {
            porcentajes.add(Math.round((agricolas * 100.0 / total) * 10.0) / 10.0);
            porcentajes.add(Math.round((pesqueros * 100.0 / total) * 10.0) / 10.0);
        } else {
            porcentajes = List.of(0.0, 0.0, 0.0);
        }

        return new EstadisticaAnalisisDTO("Distribución de Actividad", labels, valores, porcentajes);
    }
}
