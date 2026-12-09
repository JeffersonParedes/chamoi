package pe.edu.chamoi.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import pe.edu.chamoi.model.Auditoria;

import java.util.List;
import java.util.Optional;

@Repository
public interface AuditoriaRepository extends JpaRepository<Auditoria, Long>, JpaSpecificationExecutor<Auditoria> {

    @EntityGraph(attributePaths = {"usuario", "usuario.rol"})
    List<Auditoria> findByUsuarioIdOrderByFechaEventoDesc(Long usuarioId);

    @Override
    @EntityGraph(attributePaths = {"usuario", "usuario.rol"})
    Page<Auditoria> findAll(Specification<Auditoria> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"usuario", "usuario.rol"})
    Page<Auditoria> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"usuario", "usuario.rol"})
    Optional<Auditoria> findById(Long id);

    @EntityGraph(attributePaths = {"usuario", "usuario.rol"})
    List<Auditoria> findTop10ByOrderByFechaEventoDesc();

    @EntityGraph(attributePaths = {"usuario", "usuario.rol"})
    List<Auditoria> findTop5ByUsuarioIdOrderByFechaEventoDesc(Long usuarioId);

    @Query("SELECT DISTINCT a.accion FROM Auditoria a ORDER BY a.accion ASC")
    List<String> findDistinctAcciones();

    @Query("SELECT DISTINCT a.entidad FROM Auditoria a ORDER BY a.entidad ASC")
    List<String> findDistinctEntidades();
}
