package pe.edu.chamoi.dto.response;

import java.time.LocalDateTime;

public class AlertaDTO {

    private Long id;
    private String titulo;
    private String mensaje;
    private String nivel;
    private String tipo;
    private Boolean leida;
    private LocalDateTime fechaEvento;
    private Long analisisId;

    public AlertaDTO() {
    }

    public AlertaDTO(Long id, String titulo, String mensaje, String nivel, 
                     String tipo, Boolean leida, LocalDateTime fechaEvento, Long analisisId) {
        this.id = id;
        this.titulo = titulo;
        this.mensaje = mensaje;
        this.nivel = nivel;
        this.tipo = tipo;
        this.leida = leida;
        this.fechaEvento = fechaEvento;
        this.analisisId = analisisId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getNivel() {
        return nivel;
    }

    public void setNivel(String nivel) {
        this.nivel = nivel;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public Boolean getLeida() {
        return leida;
    }

    public void setLeida(Boolean leida) {
        this.leida = leida;
    }

    public LocalDateTime getFechaEvento() {
        return fechaEvento;
    }

    public void setFechaEvento(LocalDateTime fechaEvento) {
        this.fechaEvento = fechaEvento;
    }

    public Long getAnalisisId() {
        return analisisId;
    }

    public void setAnalisisId(Long analisisId) {
        this.analisisId = analisisId;
    }
}
