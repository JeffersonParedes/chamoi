package pe.edu.chamoi.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pe.edu.chamoi.annotation.Auditable;

import pe.edu.chamoi.dto.response.ChatResponseDTO;
import pe.edu.chamoi.dto.response.MensajeChatDTO;
import pe.edu.chamoi.exception.GeminiException;
import pe.edu.chamoi.model.MensajeChat;
import pe.edu.chamoi.model.Usuario;

/**
 * Servicio coordinador del módulo de Chat Inteligente.
 * Se han separado estrictamente las fases de persistencia de la comunicación con la API externa:
 * 1. El mensaje del usuario se guarda en una transacción aislada e independiente.
 * 2. La llamada a Google Gemini se realiza FUERA de cualquier transacción de base de datos,
 *    liberando inmediatamente la conexión del pool.
 * 3. La respuesta del modelo se persiste en otra transacción independiente sólo si la llamada fue exitosa.
 * 4. Si Gemini falla, NO se guarda el error como un mensaje válido en BD y se retorna un DTO de error claro.
 */
@Service
public class ChatService {

    private static final Logger logger = LoggerFactory.getLogger(ChatService.class);

    private final GeminiService geminiService;
    private final ContextoUsuarioService contextoUsuarioService;
    private final ChatPersistenceService chatPersistenceService;
    private final AuditoriaService auditoriaService;

    public ChatService(GeminiService geminiService,
                       ContextoUsuarioService contextoUsuarioService,
                       ChatPersistenceService chatPersistenceService,
                       AuditoriaService auditoriaService) {
        this.geminiService = geminiService;
        this.contextoUsuarioService = contextoUsuarioService;
        this.chatPersistenceService = chatPersistenceService;
        this.auditoriaService = auditoriaService;
    }

    /**
     * Procesa la consulta del usuario sin mantener transacciones activas de BD durante
     * la invocación a la API externa de Google Gemini.
     */
    public ChatResponseDTO procesarMensaje(Long usuarioId, String textoMensaje, String ip) {
        if (usuarioId == null) {
            return ChatResponseDTO.deError("Usuario no identificado en la sesión");
        }

        if (textoMensaje == null || textoMensaje.trim().isEmpty()) {
            return ChatResponseDTO.deError("El mensaje no puede estar vacío");
        }

        String mensajeLimpio = textoMensaje.trim();

        // 1. Obtener datos del usuario
        Usuario usuario = chatPersistenceService.obtenerUsuario(usuarioId);

        // 2. FASE TRANSACCIONAL 1: Guardar mensaje del usuario en su propia transacción
        MensajeChat mensajeUsuario = chatPersistenceService.guardarMensajeUsuario(usuarioId, mensajeLimpio);

        // 3. Obtener historial conversacional previo para contexto multi-turn (hasta 8 turnos)
        List<MensajeChat> historial = chatPersistenceService.obtenerHistorialPrevio(usuarioId, mensajeUsuario.getId(), 8);

        // 4. Construir el prompt contextualizado de forma optimizada según la intención
        String systemInstruction = contextoUsuarioService.construirContexto(usuario, mensajeLimpio);

        // 5. FASE FUERA DE TRANSACCIÓN: Llamada a Google Gemini
        String respuestaIa;
        try {
            respuestaIa = geminiService.generarRespuesta(systemInstruction, historial, mensajeLimpio);
        } catch (GeminiException ge) {
            logger.warn("Fallo controlado en Google Gemini para usuario ID {}: [Tipo: {}, HTTP: {}] {}",
                    usuarioId, ge.getErrorType(), ge.getHttpStatusCode(), ge.getMessage());

            // NO se guarda en base de datos como respuesta válida del modelo
            auditoriaService.registrar(
                    usuarioId,
                    "ERROR_CHAT_IA",
                    "MensajeChat",
                    mensajeUsuario.getId(),
                    "Fallo al invocar IA: " + ge.getErrorType() + " - " + ge.getMessage(),
                    ip
            );

            return ChatResponseDTO.deError(ge.getMessage());

        } catch (Exception e) {
            logger.error("Error inesperado al invocar Gemini para usuario ID {}: {}", usuarioId, e.getMessage(), e);

            auditoriaService.registrar(
                    usuarioId,
                    "ERROR_CHAT_IA",
                    "MensajeChat",
                    mensajeUsuario.getId(),
                    "Error inesperado en servicio de chat: " + e.getMessage(),
                    ip
            );

            return ChatResponseDTO.deError("Ocurrió un inconveniente temporal con el servicio de IA. Por favor intenta nuevamente.");
        }

        // 6. FASE TRANSACCIONAL 2: Guardar respuesta del asistente en su propia transacción
        MensajeChat mensajeAsistente = chatPersistenceService.guardarMensajeAsistente(
                usuarioId,
                respuestaIa,
                geminiService.getModelName()
        );

        // 7. Auditoría posterior a la operación completada
        auditoriaService.registrar(
                usuarioId,
                "CONSULTA_CHAT_IA",
                "MensajeChat",
                mensajeAsistente.getId(),
                "Consulta procesada con éxito por " + geminiService.getModelName(),
                ip
        );

        return new ChatResponseDTO(
                mensajeAsistente.getId(),
                mensajeAsistente.getTipoMensaje().name(),
                mensajeAsistente.getContenido(),
                mensajeAsistente.getModeloIa(),
                mensajeAsistente.getFechaEnvio(),
                false,
                null
        );
    }

    /**
     * Retorna el historial de chat del usuario ordenado cronológicamente.
     */
    public List<MensajeChatDTO> obtenerHistorial(Long usuarioId) {
        return chatPersistenceService.obtenerHistorial(usuarioId);
    }

    /**
     * Permite reiniciar o limpiar la conversación del usuario.
     */
    @Auditable(accion = "REINICIO_HISTORIAL_CHAT", entidad = "MensajeChat", descripcion = "Reinicio de conversación con IA")
    public void limpiarHistorial(Long usuarioId) {
        chatPersistenceService.limpiarHistorial(usuarioId);
    }
}
