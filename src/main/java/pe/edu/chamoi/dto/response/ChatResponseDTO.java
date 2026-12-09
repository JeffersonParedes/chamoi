package pe.edu.chamoi.dto.response;

import java.time.LocalDateTime;

public class ChatResponseDTO {

    private Long id;
    private String tipoMensaje;
    private String contenido;
    private String modeloIa;
    private LocalDateTime fechaEnvio;
    private boolean error;
    private String mensajeError;

    public ChatResponseDTO() {
    }

    public ChatResponseDTO(Long id, String tipoMensaje, String contenido, String modeloIa, 
                           LocalDateTime fechaEnvio, boolean error, String mensajeError) {
        this.id = id;
        this.tipoMensaje = tipoMensaje;
        this.contenido = contenido;
        this.modeloIa = modeloIa;
        this.fechaEnvio = fechaEnvio;
        this.error = error;
        this.mensajeError = mensajeError;
    }

    public static ChatResponseDTO deError(String mensajeError) {
        return new ChatResponseDTO(null, "SISTEMA", null, null, LocalDateTime.now(), true, mensajeError);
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

    public boolean isError() {
        return error;
    }

    public void setError(boolean error) {
        this.error = error;
    }

    public String getMensajeError() {
        return mensajeError;
    }

    public void setMensajeError(String mensajeError) {
        this.mensajeError = mensajeError;
    }
}
