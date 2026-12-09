package pe.edu.chamoi.dto.response;

public class DashboardAdminDTO {

    private long totalUsuarios;
    private long usuariosActivos;
    private long totalAgricultores;
    private long totalPescadores;
    private long totalAdministradores;
    private long totalAnalisis;
    private long totalAnalisisAgricolas;
    private long totalAnalisisPesqueros;
    private long analisisCompletados;
    private long analisisPendientes;

    public DashboardAdminDTO() {
    }

    public DashboardAdminDTO(long totalUsuarios, long usuariosActivos, long totalAgricultores, 
                             long totalPescadores, long totalAdministradores, long totalAnalisis, 
                             long totalAnalisisAgricolas, long totalAnalisisPesqueros, 
                             long analisisCompletados, long analisisPendientes) {
        this.totalUsuarios = totalUsuarios;
        this.usuariosActivos = usuariosActivos;
        this.totalAgricultores = totalAgricultores;
        this.totalPescadores = totalPescadores;
        this.totalAdministradores = totalAdministradores;
        this.totalAnalisis = totalAnalisis;
        this.totalAnalisisAgricolas = totalAnalisisAgricolas;
        this.totalAnalisisPesqueros = totalAnalisisPesqueros;
        this.analisisCompletados = analisisCompletados;
        this.analisisPendientes = analisisPendientes;
    }

    public long getTotalUsuarios() {
        return totalUsuarios;
    }

    public void setTotalUsuarios(long totalUsuarios) {
        this.totalUsuarios = totalUsuarios;
    }

    public long getUsuariosActivos() {
        return usuariosActivos;
    }

    public void setUsuariosActivos(long usuariosActivos) {
        this.usuariosActivos = usuariosActivos;
    }

    public long getTotalAgricultores() {
        return totalAgricultores;
    }

    public void setTotalAgricultores(long totalAgricultores) {
        this.totalAgricultores = totalAgricultores;
    }

    public long getTotalPescadores() {
        return totalPescadores;
    }

    public void setTotalPescadores(long totalPescadores) {
        this.totalPescadores = totalPescadores;
    }

    public long getTotalAdministradores() {
        return totalAdministradores;
    }

    public void setTotalAdministradores(long totalAdministradores) {
        this.totalAdministradores = totalAdministradores;
    }

    public long getTotalAnalisis() {
        return totalAnalisis;
    }

    public void setTotalAnalisis(long totalAnalisis) {
        this.totalAnalisis = totalAnalisis;
    }

    public long getTotalAnalisisAgricolas() {
        return totalAnalisisAgricolas;
    }

    public void setTotalAnalisisAgricolas(long totalAnalisisAgricolas) {
        this.totalAnalisisAgricolas = totalAnalisisAgricolas;
    }

    public long getTotalAnalisisPesqueros() {
        return totalAnalisisPesqueros;
    }

    public void setTotalAnalisisPesqueros(long totalAnalisisPesqueros) {
        this.totalAnalisisPesqueros = totalAnalisisPesqueros;
    }

    public long getAnalisisCompletados() {
        return analisisCompletados;
    }

    public void setAnalisisCompletados(long analisisCompletados) {
        this.analisisCompletados = analisisCompletados;
    }

    public long getAnalisisPendientes() {
        return analisisPendientes;
    }

    public void setAnalisisPendientes(long analisisPendientes) {
        this.analisisPendientes = analisisPendientes;
    }
}
