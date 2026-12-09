package pe.edu.chamoi;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.chamoi.dto.request.AnalisisRequest;
import pe.edu.chamoi.dto.request.AuditoriaFiltroDTO;
import pe.edu.chamoi.dto.request.PerfilAgricultorRequest;
import pe.edu.chamoi.dto.request.RegistroRequest;
import pe.edu.chamoi.dto.response.AuditoriaDetalleDTO;
import pe.edu.chamoi.dto.response.DashboardAdminDTO;
import pe.edu.chamoi.dto.response.EstadisticaAnalisisDTO;
import pe.edu.chamoi.model.Analisis;
import pe.edu.chamoi.model.Auditoria;
import pe.edu.chamoi.model.PerfilAgricultor;
import pe.edu.chamoi.model.Usuario;
import pe.edu.chamoi.model.enums.EstadoUsuario;
import pe.edu.chamoi.repository.AuditoriaRepository;
import pe.edu.chamoi.service.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class Fase8IntegrationTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private PerfilService perfilService;

    @Autowired
    private AnalisisService analisisService;

    @Autowired
    private ChatService chatService;

    @Autowired
    private AuditoriaService auditoriaService;

    @Autowired
    private AuditoriaRepository auditoriaRepository;

    @Autowired
    private DashboardService dashboardService;

    @org.junit.jupiter.api.BeforeEach
    void setup() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("1. Auditoría automática: Registro de usuario y actualización de estado")
    void testAuditoriaUsuarioYEstado() {
        String correoUnico = "agri_test_" + System.currentTimeMillis() + "@chamoi.pe";
        RegistroRequest reg = new RegistroRequest();
        reg.setNombres("Carlos");
        reg.setApellidos("Vargas");
        reg.setCorreo(correoUnico);
        reg.setPassword("Password123!");
        reg.setTelefono("987654321");
        reg.setRolNombre("AGRICULTOR");

        Usuario usuario = authService.registrar(reg, "192.168.1.50");
        assertNotNull(usuario);
        assertNotNull(usuario.getId());

        // Verificar evento de REGISTRO_USUARIO en auditoría
        List<Auditoria> auditorias = auditoriaRepository.findByUsuarioIdOrderByFechaEventoDesc(usuario.getId());
        assertFalse(auditorias.isEmpty(), "Debe existir al menos un evento de auditoría para el usuario registrado");
        
        boolean tieneRegistro = auditorias.stream().anyMatch(a -> "REGISTRO_USUARIO".equals(a.getAccion()));
        assertTrue(tieneRegistro, "Debe registrarse la acción REGISTRO_USUARIO");

        // Cambiar estado del usuario y verificar auditoría automática
        Usuario usuarioModificado = usuarioService.cambiarEstado(usuario.getId());
        assertEquals(EstadoUsuario.INACTIVO, usuarioModificado.getEstado());

        List<Auditoria> auditoriasPostCambio = auditoriaRepository.findByUsuarioIdOrderByFechaEventoDesc(usuario.getId());
        boolean tieneCambioEstado = auditoriasPostCambio.stream().anyMatch(a -> "CAMBIO_ESTADO_USUARIO".equals(a.getAccion()));
        assertTrue(tieneCambioEstado, "Debe registrarse la acción CAMBIO_ESTADO_USUARIO");
    }

    @Test
    @DisplayName("2. Auditoría automática: Perfil, Análisis y Recomendaciones")
    void testAuditoriaPerfilYAnalisis() {
        String correo = "pesca_test_" + System.currentTimeMillis() + "@chamoi.pe";
        RegistroRequest reg = new RegistroRequest();
        reg.setNombres("Miguel");
        reg.setApellidos("Grau");
        reg.setCorreo(correo);
        reg.setPassword("Password123!");
        reg.setRolNombre("AGRICULTOR");

        Usuario u = authService.registrar(reg, "10.0.0.1");

        // Guardar perfil
        PerfilAgricultorRequest reqPerfil = new PerfilAgricultorRequest();
        reqPerfil.setDepartamento("La Libertad");
        reqPerfil.setProvincia("Trujillo");
        reqPerfil.setDistrito("Simbal");
        reqPerfil.setAreaTerreno(new BigDecimal("8.5"));
        reqPerfil.setUnidadArea("ha");
        reqPerfil.setTipoTerreno("Franco");
        reqPerfil.setSistemaRiego("Aspersión");
        reqPerfil.setObjetivo("Mejorar rendimiento de maíz");

        PerfilAgricultor perfil = perfilService.guardarPerfilAgricultor(u.getId(), reqPerfil, "10.0.0.1");
        assertNotNull(perfil);

        // Solicitar análisis
        AnalisisRequest reqAnalisis = new AnalisisRequest();
        reqAnalisis.setPregunta("¿Es seguro sembrar con las bajas temperaturas actuales?");
        reqAnalisis.setEtapaCultivo("Floración");
        reqAnalisis.setAreaCultivada(new BigDecimal("5.0"));
        reqAnalisis.setTipoSuelo("Franco");
        reqAnalisis.setDisponibilidadAgua("Regular");

        Analisis analisis = analisisService.solicitarAnalisisAgricola(u.getId(), reqAnalisis, "10.0.0.1");
        assertNotNull(analisis);
        assertNotNull(analisis.getId());

        // Verificar trazabilidad de eventos
        List<Auditoria> logs = auditoriaRepository.findByUsuarioIdOrderByFechaEventoDesc(u.getId());
        
        boolean tieneActualizacionPerfil = logs.stream().anyMatch(a -> "ACTUALIZACION_PERFIL".equals(a.getAccion()));
        boolean tieneSolicitudAnalisis = logs.stream().anyMatch(a -> "SOLICITUD_ANALISIS".equals(a.getAccion()));
        boolean tieneFinalizacionAnalisis = logs.stream().anyMatch(a -> "FINALIZACION_ANALISIS".equals(a.getAccion()));
        boolean tieneRecomendaciones = logs.stream().anyMatch(a -> "GENERACION_RECOMENDACIONES".equals(a.getAccion()));

        assertTrue(tieneActualizacionPerfil, "Debe registrarse ACTUALIZACION_PERFIL");
        assertTrue(tieneSolicitudAnalisis, "Debe registrarse SOLICITUD_ANALISIS");
        assertTrue(tieneFinalizacionAnalisis, "Debe registrarse FINALIZACION_ANALISIS");
        assertTrue(tieneRecomendaciones, "Debe registrarse GENERACION_RECOMENDACIONES");
    }

    @Test
    @DisplayName("3. Auditoría de Chat: Reinicio de historial")
    void testAuditoriaChatReinicio() {
        String correo = "chat_test_" + System.currentTimeMillis() + "@chamoi.pe";
        RegistroRequest reg = new RegistroRequest();
        reg.setNombres("Ana");
        reg.setApellidos("Mendoza");
        reg.setCorreo(correo);
        reg.setPassword("Password123!");
        reg.setRolNombre("AGRICULTOR");

        Usuario u = authService.registrar(reg, "127.0.0.1");

        chatService.limpiarHistorial(u.getId());

        List<Auditoria> logs = auditoriaRepository.findByUsuarioIdOrderByFechaEventoDesc(u.getId());
        boolean tieneReinicioChat = logs.stream().anyMatch(a -> "REINICIO_HISTORIAL_CHAT".equals(a.getAccion()));
        assertTrue(tieneReinicioChat, "Debe registrarse REINICIO_HISTORIAL_CHAT");
    }

    @Test
    @DisplayName("4. Filtros avanzados de auditoría con JPA Specification y paginación")
    void testFiltrosAuditoriaSpecification() {
        // Ejecutar un evento para garantizar datos
        auditoriaService.registrar(null, "TEST_FILTRO_ACCION", "SistemaPrueba", 999L, "Prueba de filtro de auditoría", "127.0.0.1");

        // Filtro por acción
        AuditoriaFiltroDTO filtroAccion = new AuditoriaFiltroDTO();
        filtroAccion.setAccion("TEST_FILTRO_ACCION");
        Pageable pageable = PageRequest.of(0, 10, Sort.by("fechaEvento").descending());

        Page<Auditoria> resAccion = auditoriaService.listarConFiltrosYPaginacion(filtroAccion, pageable);
        assertFalse(resAccion.isEmpty(), "Debe encontrar registros con la acción TEST_FILTRO_ACCION");
        resAccion.forEach(a -> assertEquals("TEST_FILTRO_ACCION", a.getAccion()));

        // Filtro por entidad
        AuditoriaFiltroDTO filtroEntidad = new AuditoriaFiltroDTO();
        filtroEntidad.setEntidad("SistemaPrueba");
        Page<Auditoria> resEntidad = auditoriaService.listarConFiltrosYPaginacion(filtroEntidad, pageable);
        assertFalse(resEntidad.isEmpty());
        resEntidad.forEach(a -> assertEquals("SistemaPrueba", a.getEntidad()));

        // Filtro por fecha (hoy)
        AuditoriaFiltroDTO filtroFecha = new AuditoriaFiltroDTO();
        filtroFecha.setFechaInicio(LocalDate.now());
        filtroFecha.setFechaFin(LocalDate.now());
        Page<Auditoria> resFecha = auditoriaService.listarConFiltrosYPaginacion(filtroFecha, pageable);
        assertFalse(resFecha.isEmpty(), "Debe encontrar eventos registrados en el día de hoy");

        // Detalle de auditoría
        Auditoria primerEvento = resAccion.getContent().get(0);
        AuditoriaDetalleDTO detalle = auditoriaService.obtenerDetalle(primerEvento.getId());
        assertNotNull(detalle);
        assertEquals(primerEvento.getId(), detalle.getId());
        assertEquals("TEST_FILTRO_ACCION", detalle.getAccion());
        assertEquals("SistemaPrueba", detalle.getEntidad());
    }

    @Test
    @DisplayName("5. Módulo de Usuarios: Búsqueda avanzada por ID, nombre, rol y estado")
    void testGestionUsuariosFiltros() {
        Map<String, Long> stats = usuarioService.contarPorRolYEstado();
        assertNotNull(stats);
        assertTrue(stats.containsKey("total"));
        assertTrue(stats.containsKey("activos"));
        assertTrue(stats.containsKey("agricultores"));
        assertTrue(stats.containsKey("pescadores"));
        assertTrue(stats.containsKey("admins"));

        // Listar con filtro por rol ADMIN
        Page<Usuario> admins = usuarioService.listarConFiltrosYPaginacion("ADMIN", null, null, 0, 10);
        assertNotNull(admins);
        assertFalse(admins.isEmpty());
        admins.forEach(u -> assertEquals("ADMIN", u.getRol().getNombre()));

        // Listar con filtro por estado ACTIVO
        Page<Usuario> activos = usuarioService.listarConFiltrosYPaginacion(null, "ACTIVO", null, 0, 10);
        assertNotNull(activos);
        activos.forEach(u -> assertEquals(EstadoUsuario.ACTIVO, u.getEstado()));

        // Búsqueda por texto (ej: "admin")
        Page<Usuario> busquedaAdmin = usuarioService.listarConFiltrosYPaginacion(null, null, "admin", 0, 10);
        assertNotNull(busquedaAdmin);
        assertFalse(busquedaAdmin.isEmpty());
    }

    @Test
    @DisplayName("6. Dashboard Administrativo: Indicadores KPI reales y gráficos")
    void testDashboardAdminKPIs() {
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("admin@chamoi.pe", "N/A", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")))
        );
        DashboardAdminDTO kpi = dashboardService.obtenerDashboardAdmin();
        assertNotNull(kpi);
        assertTrue(kpi.getTotalUsuarios() >= 1, "Debe existir al menos el usuario admin inicial");
        assertTrue(kpi.getTotalAdministradores() >= 1);
        
        long totalAuditorias = auditoriaService.contarTotal();
        assertTrue(totalAuditorias >= 0);

        List<Auditoria> ultimas = auditoriaService.obtenerUltimas(5);
        assertNotNull(ultimas);

        // Gráfico de distribución de usuarios
        EstadisticaAnalisisDTO distUsuarios = dashboardService.obtenerDistribucionUsuariosAdmin();
        assertNotNull(distUsuarios);
        assertEquals(3, distUsuarios.getLabels().size());

        // Gráfico de distribución de actividades
        EstadisticaAnalisisDTO distActividad = dashboardService.obtenerDistribucionActividadAdmin();
        assertNotNull(distActividad);
        assertEquals(2, distActividad.getLabels().size());
    }
}
