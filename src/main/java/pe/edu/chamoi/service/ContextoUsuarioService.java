package pe.edu.chamoi.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.chamoi.model.*;
import pe.edu.chamoi.repository.*;

import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Servicio optimizado de contexto para el Asistente Inteligente CHAMOI.
 * Implementa clasificación inteligente de intención en el mensaje del usuario para:
 * 1. Saludos y cortesía: Contexto mínimo, sin consultas pesadas a BD ni saturación de tokens.
 * 2. Consultas sobre análisis previos: Consulta y carga los análisis y recomendaciones necesarios.
 * 3. Consultas agrícolas: Carga el perfil agronómico (suelo, riego, ubicación) sin análisis a menos que se requieran.
 * 4. Consultas pesqueras: Carga el perfil pesquero (embarcación, zona de pesca, tipo) sin análisis a menos que se requieran.
 */
@Service
@Transactional(readOnly = true)
public class ContextoUsuarioService {

    private final PerfilAgricultorRepository perfilAgricultorRepository;
    private final PerfilPescadorRepository perfilPescadorRepository;
    private final AnalisisRepository analisisRepository;
    private final RecomendacionRepository recomendacionRepository;
    private final UsuarioRepository usuarioRepository;

    private static final DateTimeFormatter FECHA_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public enum IntencionMensaje {
        SALUDO_GENERAL,
        CONSULTA_ANALISIS,
        CONSULTA_AGRICOLA,
        CONSULTA_PESQUERA,
        CONSULTA_GENERAL
    }

    public ContextoUsuarioService(PerfilAgricultorRepository perfilAgricultorRepository,
                                  PerfilPescadorRepository perfilPescadorRepository,
                                  AnalisisRepository analisisRepository,
                                  RecomendacionRepository recomendacionRepository,
                                  UsuarioRepository usuarioRepository) {
        this.perfilAgricultorRepository = perfilAgricultorRepository;
        this.perfilPescadorRepository = perfilPescadorRepository;
        this.analisisRepository = analisisRepository;
        this.recomendacionRepository = recomendacionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Construye el contexto considerando el mensaje del usuario para optimizar la carga
     * de datos y reducir la cantidad de tokens enviados al modelo.
     */
    public String construirContexto(Usuario usuario, String mensajeUsuario) {
        IntencionMensaje intencion = clasificarIntencion(mensajeUsuario);
        return generarPromptPorIntencion(usuario, intencion);
    }

    /**
     * Sobrecarga de compatibilidad hacia atrás cuando no se provee el mensaje específico.
     */
    public String construirContexto(Usuario usuario) {
        return construirContexto(usuario, null);
    }

    /**
     * Clasifica el mensaje del usuario de manera liviana y eficiente sin sobrecosto de cómputo.
     */
    public IntencionMensaje clasificarIntencion(String mensaje) {
        if (mensaje == null || mensaje.isBlank()) {
            return IntencionMensaje.CONSULTA_GENERAL;
        }

        String texto = normalizarTexto(mensaje);

        // 1. Detección de saludos y cortesías generales
        if (esSaludoOCortesia(texto)) {
            return IntencionMensaje.SALUDO_GENERAL;
        }

        // 2. Detección de preguntas sobre análisis anteriores
        if (contieneTerminos(texto,
                "analisis", "mi analisis", "mis analisis", "ultimo analisis", "anteriores analisis",
                "resultado", "resultados", "diagnostico", "diagnosticos", "riesgo", "nivel de riesgo",
                "recomendacion", "recomendaciones", "historial", "evaluacion", "evaluaciones",
                "que me recomendaste", "situacion evaluada", "ultimo reporte", "reporte previo")) {
            return IntencionMensaje.CONSULTA_ANALISIS;
        }

        // 3. Detección de preguntas específicas del sector agrícola
        if (contieneTerminos(texto,
                "cultivo", "cultivos", "riego", "suelo", "suelos", "tierra", "fertilizante", "fertilizantes",
                "abono", "plaga", "plagas", "enfermedad", "enfermedades", "siembra", "cosecha", "terreno",
                "hectarea", "hectareas", "poda", "fumigar", "fumigacion", "pesticida", "insecticida",
                "senasa", "midagri", "pasion", "maiz", "papa", "palta", "uva", "esparrago", "arroz", "quinua")) {
            return IntencionMensaje.CONSULTA_AGRICOLA;
        }

        // 4. Detección de preguntas específicas del sector pesquero
        if (contieneTerminos(texto,
                "pesca", "pescar", "pesquero", "pesquera", "pez", "peces", "especie", "especies",
                "mar", "marino", "marina", "faena", "faenas", "embarcacion", "embarcaciones", "bote",
                "lancha", "puerto", "caleta", "veda", "vedas", "marea", "mareas", "red", "redes",
                "aparejo", "captura", "capturas", "imarpe", "produce", "anchoveta", "bonito", "pota",
                "jurel", "caballa", "merluza", "perico", "concha de abanico")) {
            return IntencionMensaje.CONSULTA_PESQUERA;
        }

        return IntencionMensaje.CONSULTA_GENERAL;
    }

    private String generarPromptPorIntencion(Usuario usuario, IntencionMensaje intencion) {
        StringBuilder sb = new StringBuilder();

        sb.append("Eres CHAMOI, el Asistente Conversacional Inteligente para los sectores agrícola y pesquero del Perú.\n");
        sb.append("Tu estilo es respetuoso, empático, claro, conciso y técnicamente riguroso, adaptado a la terminología del campo y mar peruanos.\n");
        sb.append("DIRECTIVAS:\n");
        sb.append("- Brinda consejos directos, prácticos y sostenibles alineados a entidades peruanas (SENASA, IMARPE, MIDAGRI, PRODUCE).\n");
        sb.append("- Usa formato Markdown limpio (viñetas cortas y negritas) para facilitar la lectura rápida en campo.\n");
        sb.append("- Si la consulta no guarda relación con agricultura, pesca o el uso de CHAMOI, indica cortésmente tu especialidad.\n\n");

        if (usuario == null) {
            sb.append("USUARIO: Invitado / Anónimo.\n");
            return sb.toString();
        }

        String rol = "USUARIO";
        try {
            if (usuario.getRol() != null) {
                rol = usuario.getRol().getNombre();
            }
        } catch (Exception e) {
            if (usuario.getId() != null) {
                Usuario uDb = usuarioRepository.findById(usuario.getId()).orElse(null);
                if (uDb != null && uDb.getRol() != null) {
                    rol = uDb.getRol().getNombre();
                }
            }
        }
        String nombre = usuario.getNombres() != null ? usuario.getNombres().trim() : "Usuario";
        boolean esAgri = "ROLE_AGRICULTOR".equalsIgnoreCase(rol) || "AGRICULTOR".equalsIgnoreCase(rol);
        boolean esPesca = "ROLE_PESCADOR".equalsIgnoreCase(rol) || "PESCADOR".equalsIgnoreCase(rol);

        sb.append("USUARIO ACTUAL: ").append(nombre).append(" (Rol: ").append(rol).append(")\n\n");

        // CASO 1: SALUDO O CORTESÍA GENERAL (Contexto mínimo ultra-rápido)
        if (intencion == IntencionMensaje.SALUDO_GENERAL) {
            sb.append("CONTEXTO DE INTERACCIÓN:\n");
            sb.append("El usuario está iniciando conversación o enviando un saludo/agradecimiento.\n");
            sb.append("Responde cordialmente por su nombre y pregúntale brevemente en qué labor de su jornada ");
            if (esAgri) {
                sb.append("agrícola (cultivos, riego, plagas o análisis) puedes apoyarle hoy.\n");
            } else if (esPesca) {
                sb.append("pesquera (faena, condiciones marinas, vedas o análisis) puedes apoyarle hoy.\n");
            } else {
                sb.append("agro-pesquera puedes apoyarle hoy.\n");
            }
            return sb.toString();
        }

        // CASO 2: CONSULTA ESPECÍFICA SOBRE ANÁLISIS PREVIOS
        if (intencion == IntencionMensaje.CONSULTA_ANALISIS) {
            sb.append("CONTEXTO PRIORITARIO: El usuario consulta específicamente sobre sus análisis previos o recomendaciones en CHAMOI.\n\n");
            if (esAgri) {
                agregarPerfilAgricultor(sb, usuario);
                agregarAnalisisAgricolas(sb, usuario, 3);
            } else if (esPesca) {
                agregarPerfilPescador(sb, usuario);
                agregarAnalisisPesqueros(sb, usuario, 3);
            } else {
                agregarAnalisisAgricolas(sb, usuario, 2);
                agregarAnalisisPesqueros(sb, usuario, 2);
            }
            return sb.toString();
        }

        // CASO 3: CONSULTA AGRÍCOLA
        if (intencion == IntencionMensaje.CONSULTA_AGRICOLA || (intencion == IntencionMensaje.CONSULTA_GENERAL && esAgri)) {
            agregarPerfilAgricultor(sb, usuario);
            // Se incluye resumen de último análisis solo como apoyo referencial
            agregarAnalisisAgricolas(sb, usuario, 1);
            return sb.toString();
        }

        // CASO 4: CONSULTA PESQUERA
        if (intencion == IntencionMensaje.CONSULTA_PESQUERA || (intencion == IntencionMensaje.CONSULTA_GENERAL && esPesca)) {
            agregarPerfilPescador(sb, usuario);
            agregarAnalisisPesqueros(sb, usuario, 1);
            return sb.toString();
        }

        // CASO 5: CONSULTA GENERAL (Admin o rol no especificado)
        sb.append("CONTEXTO: Consulta general sobre la plataforma CHAMOI y buenas prácticas de producción.\n");
        return sb.toString();
    }

    private void agregarPerfilAgricultor(StringBuilder sb, Usuario usuario) {
        sb.append("=== PERFIL DEL PRODUCTOR AGRÍCOLA ===\n");
        PerfilAgricultor perfil = perfilAgricultorRepository.findByUsuarioId(usuario.getId()).orElse(null);
        if (perfil != null) {
            sb.append("- Ubicación: ").append(valorOSinDatos(perfil.getDepartamento())).append(" / ")
              .append(valorOSinDatos(perfil.getProvincia())).append(" / ")
              .append(valorOSinDatos(perfil.getDistrito())).append("\n");
            if (perfil.getAreaTerreno() != null) {
                sb.append("- Terreno: ").append(perfil.getAreaTerreno()).append(" ").append(valorOSinDatos(perfil.getUnidadArea())).append("\n");
            }
            sb.append("- Tipo suelo: ").append(valorOSinDatos(perfil.getTipoTerreno())).append("\n");
            sb.append("- Riego: ").append(valorOSinDatos(perfil.getSistemaRiego())).append("\n");
            sb.append("- Situación actual: ").append(valorOSinDatos(perfil.getSituacionActual())).append("\n\n");
        } else {
            sb.append("- Sin ficha de perfil agrícola registrada.\n\n");
        }
    }

    private void agregarPerfilPescador(StringBuilder sb, Usuario usuario) {
        sb.append("=== PERFIL DEL PESCADOR ===\n");
        PerfilPescador perfil = perfilPescadorRepository.findByUsuarioId(usuario.getId()).orElse(null);
        if (perfil != null) {
            sb.append("- Ubicación: ").append(valorOSinDatos(perfil.getDepartamento())).append(" / ")
              .append(valorOSinDatos(perfil.getProvincia())).append("\n");
            sb.append("- Zona habitual: ").append(valorOSinDatos(perfil.getZonaActividad())).append("\n");
            sb.append("- Tipo de pesca: ").append(valorOSinDatos(perfil.getTipoPesca())).append("\n");
            sb.append("- Embarcación: ").append(valorOSinDatos(perfil.getEmbarcacion())).append("\n");
            sb.append("- Situación actual: ").append(valorOSinDatos(perfil.getSituacionActual())).append("\n\n");
        } else {
            sb.append("- Sin ficha de perfil pesquero registrada.\n\n");
        }
    }

    private void agregarAnalisisAgricolas(StringBuilder sb, Usuario usuario, int limite) {
        List<Analisis> lista = analisisRepository.findTop3ByUsuarioIdOrderByFechaSolicitudDesc(usuario.getId());
        if (lista.isEmpty()) {
            sb.append("HISTORIAL AGRÍCOLA: Sin análisis previos registrados.\n");
            return;
        }

        sb.append("=== ANÁLISIS AGRÍCOLAS RECIENTES (Últimos ").append(Math.min(limite, lista.size())).append(") ===\n");
        int count = 0;
        for (Analisis a : lista) {
            if (++count > limite) break;
            sb.append(String.format("• Análisis #%d (%s, Riesgo: %s):\n",
                    a.getId(),
                    a.getFechaSolicitud() != null ? a.getFechaSolicitud().format(FECHA_FORMATTER) : "N/D",
                    (a.getResultadoAnalisis() != null && a.getResultadoAnalisis().getNivelRiesgo() != null)
                            ? a.getResultadoAnalisis().getNivelRiesgo().name() : "NO_DETERMINADO"));

            if (a.getSituacionAgricola() != null) {
                SituacionAgricola s = a.getSituacionAgricola();
                String cultivo = s.getCultivo() != null ? s.getCultivo().getNombre() : "No especificado";
                sb.append("   - Cultivo: ").append(cultivo)
                  .append(" | Etapa: ").append(valorOSinDatos(s.getEtapaCultivo()))
                  .append(" | Problema: ").append(valorOSinDatos(s.getProblemaPrincipal())).append("\n");
            }
            if (a.getResultadoAnalisis() != null) {
                sb.append("   - Diagnóstico: ").append(valorOSinDatos(a.getResultadoAnalisis().getResumen())).append("\n");
                List<Recomendacion> recs = recomendacionRepository.findByResultadoId(a.getResultadoAnalisis().getId());
                if (!recs.isEmpty()) {
                    sb.append("   - Recomendaciones clave:\n");
                    for (Recomendacion r : recs) {
                        sb.append("     * [").append(r.getPrioridad() != null ? r.getPrioridad().name() : "MEDIA").append("] ")
                          .append(r.getTitulo() != null ? r.getTitulo() : "").append(": ")
                          .append(r.getDescripcion() != null ? r.getDescripcion() : "").append("\n");
                    }
                }
            }
        }
        sb.append("\n");
    }

    private void agregarAnalisisPesqueros(StringBuilder sb, Usuario usuario, int limite) {
        List<Analisis> lista = analisisRepository.findTop3ByUsuarioIdOrderByFechaSolicitudDesc(usuario.getId());
        if (lista.isEmpty()) {
            sb.append("HISTORIAL PESQUERO: Sin análisis previos registrados.\n");
            return;
        }

        sb.append("=== ANÁLISIS PESQUEROS RECIENTES (Últimos ").append(Math.min(limite, lista.size())).append(") ===\n");
        int count = 0;
        for (Analisis a : lista) {
            if (++count > limite) break;
            sb.append(String.format("• Análisis #%d (%s, Riesgo: %s):\n",
                    a.getId(),
                    a.getFechaSolicitud() != null ? a.getFechaSolicitud().format(FECHA_FORMATTER) : "N/D",
                    (a.getResultadoAnalisis() != null && a.getResultadoAnalisis().getNivelRiesgo() != null)
                            ? a.getResultadoAnalisis().getNivelRiesgo().name() : "NO_DETERMINADO"));

            if (a.getSituacionPesquera() != null) {
                SituacionPesquera s = a.getSituacionPesquera();
                String especie = s.getEspecie() != null ? s.getEspecie().getNombre() : "No especificada";
                sb.append("   - Especie: ").append(especie)
                  .append(" | Zona: ").append(valorOSinDatos(s.getZonaActividad()))
                  .append(" | Condiciones: ").append(valorOSinDatos(s.getCondicionesObservadas())).append("\n");
            }
            if (a.getResultadoAnalisis() != null) {
                sb.append("   - Diagnóstico: ").append(valorOSinDatos(a.getResultadoAnalisis().getResumen())).append("\n");
                List<Recomendacion> recs = recomendacionRepository.findByResultadoId(a.getResultadoAnalisis().getId());
                if (!recs.isEmpty()) {
                    sb.append("   - Recomendaciones clave:\n");
                    for (Recomendacion r : recs) {
                        sb.append("     * [").append(r.getPrioridad() != null ? r.getPrioridad().name() : "MEDIA").append("] ")
                          .append(r.getTitulo() != null ? r.getTitulo() : "").append(": ")
                          .append(r.getDescripcion() != null ? r.getDescripcion() : "").append("\n");
                    }
                }
            }
        }
        sb.append("\n");
    }

    private boolean esSaludoOCortesia(String texto) {
        if (texto.length() > 60) return false;
        return texto.matches("^(hola|buenos dias|buenas tardes|buenas noches|que tal|como estas|saludos|chao|adios|hasta luego|muchas gracias|gracias|quien eres|que haces|ayuda|start|menu|inicio)[!?. ]*$")
                || texto.equals("hola")
                || texto.startsWith("hola ")
                || texto.equals("buenos dias")
                || texto.equals("buenas tardes")
                || texto.equals("buenas noches")
                || texto.equals("como estas");
    }

    private boolean contieneTerminos(String texto, String... terminos) {
        for (String termino : terminos) {
            if (texto.contains(termino)) {
                return true;
            }
        }
        return false;
    }

    private String normalizarTexto(String texto) {
        if (texto == null) return "";
        String limpio = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return limpio.toLowerCase(Locale.ROOT).trim();
    }

    private String valorOSinDatos(String valor) {
        return (valor != null && !valor.isBlank()) ? valor.trim() : "No especificado";
    }
}
