package pe.edu.chamoi.dto.response;

import java.util.ArrayList;
import java.util.List;

public class EstadisticaAnalisisDTO {

    private String titulo;
    private List<String> labels = new ArrayList<>();
    private List<Long> valores = new ArrayList<>();
    private List<Double> porcentajes = new ArrayList<>();

    public EstadisticaAnalisisDTO() {
    }

    public EstadisticaAnalisisDTO(String titulo, List<String> labels, List<Long> valores) {
        this.titulo = titulo;
        this.labels = labels != null ? labels : new ArrayList<>();
        this.valores = valores != null ? valores : new ArrayList<>();
        this.porcentajes = new ArrayList<>();
    }

    public EstadisticaAnalisisDTO(String titulo, List<String> labels, List<Long> valores, List<Double> porcentajes) {
        this.titulo = titulo;
        this.labels = labels != null ? labels : new ArrayList<>();
        this.valores = valores != null ? valores : new ArrayList<>();
        this.porcentajes = porcentajes != null ? porcentajes : new ArrayList<>();
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public List<String> getLabels() {
        return labels;
    }

    public void setLabels(List<String> labels) {
        this.labels = labels;
    }

    public List<Long> getValores() {
        return valores;
    }

    public void setValores(List<Long> valores) {
        this.valores = valores;
    }

    public List<Double> getPorcentajes() {
        return porcentajes;
    }

    public void setPorcentajes(List<Double> porcentajes) {
        this.porcentajes = porcentajes;
    }
}
