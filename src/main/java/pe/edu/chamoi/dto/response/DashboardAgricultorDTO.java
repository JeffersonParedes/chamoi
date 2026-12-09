package pe.edu.chamoi.dto.response;

public class DashboardAgricultorDTO {

    private long totalAnalisis;
    private long riesgoAlto;
    private long riesgoMedio;
    private long riesgoBajo;
    private boolean perfilCompleto;
    private long totalAlertasNoLeidas;

    public DashboardAgricultorDTO() {
    }

    public DashboardAgricultorDTO(long totalAnalisis, long riesgoAlto, long riesgoMedio, 
                                  long riesgoBajo, boolean perfilCompleto, long totalAlertasNoLeidas) {
        this.totalAnalisis = totalAnalisis;
        this.riesgoAlto = riesgoAlto;
        this.riesgoMedio = riesgoMedio;
        this.riesgoBajo = riesgoBajo;
        this.perfilCompleto = perfilCompleto;
        this.totalAlertasNoLeidas = totalAlertasNoLeidas;
    }

    public long getTotalAnalisis() {
        return totalAnalisis;
    }

    public void setTotalAnalisis(long totalAnalisis) {
        this.totalAnalisis = totalAnalisis;
    }

    public long getRiesgoAlto() {
        return riesgoAlto;
    }

    public void setRiesgoAlto(long riesgoAlto) {
        this.riesgoAlto = riesgoAlto;
    }

    public long getRiesgoMedio() {
        return riesgoMedio;
    }

    public void setRiesgoMedio(long riesgoMedio) {
        this.riesgoMedio = riesgoMedio;
    }

    public long getRiesgoBajo() {
        return riesgoBajo;
    }

    public void setRiesgoBajo(long riesgoBajo) {
        this.riesgoBajo = riesgoBajo;
    }

    public boolean isPerfilCompleto() {
        return perfilCompleto;
    }

    public void setPerfilCompleto(boolean perfilCompleto) {
        this.perfilCompleto = perfilCompleto;
    }

    public long getTotalAlertasNoLeidas() {
        return totalAlertasNoLeidas;
    }

    public void setTotalAlertasNoLeidas(long totalAlertasNoLeidas) {
        this.totalAlertasNoLeidas = totalAlertasNoLeidas;
    }
}
