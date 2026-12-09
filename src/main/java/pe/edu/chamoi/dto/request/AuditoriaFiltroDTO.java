package pe.edu.chamoi.dto.request;

import java.time.LocalDate;

/**
 * DTO para encapsular los filtros de búsqueda y consulta de auditoría.
 * Implementación tradicional sin Lombok.
 */
public class AuditoriaFiltroDTO {

    private String usuario;
    private String accion;
    private String entidad;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;

    public AuditoriaFiltroDTO() {
    }

    public AuditoriaFiltroDTO(String usuario, String accion, String entidad, LocalDate fechaInicio, LocalDate fechaFin) {
        this.usuario = usuario;
        this.accion = accion;
        this.entidad = entidad;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getAccion() {
        return accion;
    }

    public void setAccion(String accion) {
        this.accion = accion;
    }

    public String getEntidad() {
        return entidad;
    }

    public void setEntidad(String entidad) {
        this.entidad = entidad;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDate fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDate fechaFin) {
        this.fechaFin = fechaFin;
    }
}
