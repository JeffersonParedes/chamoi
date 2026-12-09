package pe.edu.chamoi.repository.specification;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import pe.edu.chamoi.dto.request.AuditoriaFiltroDTO;
import pe.edu.chamoi.model.Auditoria;
import pe.edu.chamoi.model.Usuario;

import java.util.ArrayList;
import java.util.List;

/**
 * Especificación dinámica de JPA para filtrado avanzado de registros de auditoría.
 */
public class AuditoriaSpecification {

    public static Specification<Auditoria> conFiltros(AuditoriaFiltroDTO filtro) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filtro == null) {
                return cb.conjunction();
            }

            // Filtro por usuario (nombre, apellido o correo)
            if (filtro.getUsuario() != null && !filtro.getUsuario().isBlank()) {
                String term = "%" + filtro.getUsuario().trim().toLowerCase() + "%";
                Join<Auditoria, Usuario> usuarioJoin = root.join("usuario", JoinType.LEFT);

                Predicate correoPred = cb.like(cb.lower(usuarioJoin.get("correo")), term);
                Predicate nombresPred = cb.like(cb.lower(usuarioJoin.get("nombres")), term);
                Predicate apellidosPred = cb.like(cb.lower(usuarioJoin.get("apellidos")), term);

                predicates.add(cb.or(correoPred, nombresPred, apellidosPred));
            }

            // Filtro por acción
            if (filtro.getAccion() != null && !filtro.getAccion().isBlank()) {
                predicates.add(cb.equal(root.get("accion"), filtro.getAccion().trim()));
            }

            // Filtro por entidad
            if (filtro.getEntidad() != null && !filtro.getEntidad().isBlank()) {
                predicates.add(cb.equal(root.get("entidad"), filtro.getEntidad().trim()));
            }

            // Filtro por rango de fechas
            if (filtro.getFechaInicio() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fechaEvento"), filtro.getFechaInicio().atStartOfDay()));
            }
            if (filtro.getFechaFin() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fechaEvento"), filtro.getFechaFin().atTime(23, 59, 59)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
