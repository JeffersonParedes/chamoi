package pe.edu.chamoi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pe.edu.chamoi.model.Analisis;
import pe.edu.chamoi.model.enums.EstadoAnalisis;
import pe.edu.chamoi.model.enums.NivelRiesgo;
import pe.edu.chamoi.model.enums.TipoActividad;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AnalisisRepository extends JpaRepository<Analisis, Long> {
    
    List<Analisis> findByUsuarioIdOrderByFechaSolicitudDesc(Long usuarioId);
    
    List<Analisis> findTop3ByUsuarioIdOrderByFechaSolicitudDesc(Long usuarioId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"resultadoAnalisis"})
    List<Analisis> findTop5ByUsuarioIdOrderByFechaSolicitudDesc(Long usuarioId);
    
    List<Analisis> findByEstado(EstadoAnalisis estado);
    
    long countByUsuarioId(Long usuarioId);
    
    long countByUsuarioIdAndTipoActividad(Long usuarioId, TipoActividad tipoActividad);

    @Query("SELECT COUNT(a) FROM Analisis a JOIN a.resultadoAnalisis r WHERE a.usuario.id = :usuarioId AND a.tipoActividad = :tipoActividad AND r.nivelRiesgo = :nivelRiesgo")
    long countByUsuarioIdAndTipoActividadAndRiesgo(
            @Param("usuarioId") Long usuarioId,
            @Param("tipoActividad") TipoActividad tipoActividad,
            @Param("nivelRiesgo") NivelRiesgo nivelRiesgo);

    List<Analisis> findTop10ByUsuarioIdAndTipoActividadOrderByFechaSolicitudDesc(Long usuarioId, TipoActividad tipoActividad);

    List<Analisis> findTop5ByUsuarioIdAndTipoActividadOrderByFechaSolicitudDesc(Long usuarioId, TipoActividad tipoActividad);

    long countByTipoActividad(TipoActividad tipoActividad);

    long countByEstadoIn(List<EstadoAnalisis> estados);

    @Query("SELECT a FROM Analisis a WHERE a.usuario.id = :usuarioId AND a.tipoActividad = :tipoActividad AND a.fechaSolicitud >= :desde ORDER BY a.fechaSolicitud ASC")
    List<Analisis> findEvolucionByUsuarioAndTipo(
            @Param("usuarioId") Long usuarioId,
            @Param("tipoActividad") TipoActividad tipoActividad,
            @Param("desde") LocalDateTime desde);
}
