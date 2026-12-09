package pe.edu.chamoi.dto.response;

import java.time.LocalDateTime;

public class MensajeChatDTO {

    private Long id;
    private String tipoMensaje;
    private String contenido;
    private String modeloIa;
    private LocalDateTime fechaEnvio;

    public MensajeChatDTO() {
    }

    public MensajeChatDTO(Long id, String tipoMensaje, String contenido, String modeloIa, LocalDateTime fechaEnvio) {
        this.id = id;
        this.tipoMensaje = tipoMensaje;
        this.contenido = contenido;
        this.modeloIa = modeloIa;
        this.fechaEnvio = fechaEnvio;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTipoMensaje() {
        return tipoMensaje;
    }

    public void setTipoMensaje(String tipoMensaje) {
        this.tipoMensaje = tipoMensaje;
    }

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }

    public String getModeloIa() {
        return modeloIa;
    }

    public void setModeloIa(String modeloIa) {
        this.modeloIa = modeloIa;
    }

    public LocalDateTime getFechaEnvio() {
        return fechaEnvio;
    }

    public void setFechaEnvio(LocalDateTime fechaEnvio) {
        this.fechaEnvio = fechaEnvio;
    }
}
