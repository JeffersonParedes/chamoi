package pe.edu.chamoi.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pe.edu.chamoi.model.Alerta;

import java.util.List;
import java.util.Optional;

@Repository
public interface AlertaRepository extends JpaRepository<Alerta, Long> {
    List<Alerta> findByUsuarioIdOrderByFechaEventoDesc(Long usuarioId);
    List<Alerta> findByUsuarioIdAndLeidaFalseOrderByFechaEventoDesc(Long usuarioId);
    long countByUsuarioIdAndLeidaFalse(Long usuarioId);
    boolean existsByAnalisisId(Long analisisId);
    Optional<Alerta> findByIdAndUsuarioId(Long id, Long usuarioId);
}
