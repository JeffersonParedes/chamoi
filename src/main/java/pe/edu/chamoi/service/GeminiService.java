package pe.edu.chamoi.service;

import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.google.genai.Client;
import com.google.genai.errors.ApiException;
import com.google.genai.errors.GenAiIOException;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.Part;

import pe.edu.chamoi.exception.GeminiException;
import pe.edu.chamoi.model.MensajeChat;
import pe.edu.chamoi.model.enums.TipoMensaje;

@Service
public class GeminiService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiService.class);

    @Value("${gemini.api.key:#{null}}")
    private String apiKey;

    @Value("${gemini.api.model:gemini-3.6-flash}")
    private String modelName;

    @Value("${gemini.api.timeout.connect-ms:10000}")
    private int connectTimeoutMs;

    @Value("${gemini.api.timeout.read-ms:20000}")
    private int readTimeoutMs;

    // Instancia reutilizable del cliente Gemini para evitar sobrecostos de recreación HTTP
    private volatile Client cachedClient;
    private volatile String cachedApiKey;

    public GeminiService() {
    }

    public GeminiService(String apiKey, String modelName) {
        this.apiKey = apiKey;
        this.modelName = modelName;
        this.connectTimeoutMs = 10000;
        this.readTimeoutMs = 20000;
    }

    public GeminiService(String apiKey, String modelName, int connectTimeoutMs, int readTimeoutMs) {
        this.apiKey = apiKey;
        this.modelName = modelName;
        this.connectTimeoutMs = connectTimeoutMs;
        this.readTimeoutMs = readTimeoutMs;
    }

    /**
     * Verifica si la clave de API de Gemini está presente y es válida sintácticamente.
     */
    public boolean isConfigured() {
        if (apiKey == null) {
            return false;
        }
        String trimmed = apiKey.trim();
        return !trimmed.isEmpty() && !trimmed.equalsIgnoreCase("false") && !trimmed.equalsIgnoreCase("placeholder");
    }

    public String getModelName() {
    if (modelName != null && !modelName.trim().isEmpty()) {
        return modelName.trim();
    }
    return "gemini-3.6-flash";
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public int getReadTimeoutMs() {
        return readTimeoutMs;
    }

/**
 * Obtiene o inicializa la instancia singleton del cliente oficial de Google Gemini SDK,
 * utilizando el transporte HTTP predeterminado del SDK.
 */
private Client getOrCreateClient() {
    String cleanKey = (apiKey != null) ? apiKey.trim() : "";

    if (cachedClient != null && cleanKey.equals(cachedApiKey)) {
        return cachedClient;
    }

    synchronized (this) {
        if (cachedClient != null && cleanKey.equals(cachedApiKey)) {
            return cachedClient;
        }

        logger.info("Inicializando cliente oficial Google Gen AI con transporte predeterminado");

        HttpOptions httpOptions = HttpOptions.builder()
                .timeout(60000)
                .build();

        cachedClient = Client.builder()
                .apiKey(cleanKey)
                .httpOptions(httpOptions)
                .build();

        cachedApiKey = cleanKey;
        return cachedClient;
    }
}

    /**
     * Genera la respuesta mediante Google Gemini API.
     * Mide el tiempo de respuesta, gestiona excepciones con precisión y nunca registra la API Key.
     */
    public String generarRespuesta(String systemInstruction, List<MensajeChat> historial, String nuevoMensaje) {
        if (!isConfigured()) {
            throw new GeminiException(
                    400,
                    "NOT_CONFIGURED",
                    "El servicio de inteligencia artificial no está configurado (falta GEMINI_API_KEY). "
                            + "Por favor contacte al administrador del sistema para configurar las credenciales de Google Gemini.",
                    false
            );
        }

        long inicio = System.currentTimeMillis();
        String modelo = getModelName();

        try {
            Client client = getOrCreateClient();

            // Configuración del contenido y system instruction
            GenerateContentConfig.Builder configBuilder = GenerateContentConfig.builder()
                    .temperature(0.7f);

            if (systemInstruction != null && !systemInstruction.isBlank()) {
                configBuilder.systemInstruction(Content.fromParts(Part.fromText(systemInstruction.trim())));
            }
            GenerateContentConfig config = configBuilder.build();

            // Historial conversacional multi-turn
            List<Content> contents = new ArrayList<>();
            if (historial != null && !historial.isEmpty()) {
                for (MensajeChat msg : historial) {
                    if (msg.getTipoMensaje() == TipoMensaje.USUARIO && msg.getContenido() != null && !msg.getContenido().isBlank()) {
                        contents.add(Content.builder()
                                .role("user")
                                .parts(Part.fromText(msg.getContenido().trim()))
                                .build());
                    } else if (msg.getTipoMensaje() == TipoMensaje.ASISTENTE && msg.getContenido() != null && !msg.getContenido().isBlank()) {
                        contents.add(Content.builder()
                                .role("model")
                                .parts(Part.fromText(msg.getContenido().trim()))
                                .build());
                    }
                }
            }

            // Mensaje actual del usuario
            contents.add(Content.builder()
                    .role("user")
                    .parts(Part.fromText(nuevoMensaje.trim()))
                    .build());

            // Llamada síncrona con timeouts activos
            GenerateContentResponse response = client.models.generateContent(modelo, contents, config);

            String replyText = response.text();
            if (replyText != null && !replyText.isBlank()) {
                return replyText.trim();
            }

            throw new GeminiException(
                    204,
                    "EMPTY_RESPONSE",
                    "El modelo de IA generó una respuesta vacía. Por favor formula tu consulta de otra manera.",
                    true
            );

        } catch (ApiException e) {
            int code = e.code();
            String status = e.status() != null ? e.status() : "UNKNOWN";
            String errorMsg = sanitizarMensaje(e.getMessage());

            logger.error("Error HTTP {} [{}] desde Google Gemini API: {}", code, status, errorMsg);

            if (code == 429 || "RESOURCE_EXHAUSTED".equalsIgnoreCase(status)) {
                throw new GeminiException(
                        429,
                        "QUOTA_EXCEEDED",
                        "Límite de solicitudes alcanzado en Google Gemini (cuota temporal). Por favor espera un minuto antes de enviar otra consulta.",
                        true,
                        e
                );
            } else if (code == 400 || code == 401 || code == 403 || "API_KEY_INVALID".equalsIgnoreCase(status)) {
                throw new GeminiException(
                        code,
                        "AUTH_ERROR",
                        "La clave API de Google Gemini es inválida o no cuenta con los permisos necesarios. Verifique la configuración.",
                        false,
                        e
                );
            } else if (code >= 500) {
                throw new GeminiException(
                        code,
                        "SERVER_ERROR",
                        "Los servidores de Google Gemini reportaron una falla temporal (HTTP " + code + "). Intenta nuevamente en breve.",
                        true,
                        e
                );
            } else {
                throw new GeminiException(
                        code,
                        "API_ERROR",
                        "Error al comunicarse con Google Gemini (" + code + "): " + errorMsg,
                        false,
                        e
                );
            }

        } catch (GenAiIOException e) {
            boolean isTimeout = esCausaTimeout(e);
            String errorMsg = sanitizarMensaje(e.getMessage());

            if (isTimeout) {
                logger.error("Timeout al comunicarse con Google Gemini API tras {} ms: {}", (System.currentTimeMillis() - inicio), errorMsg);
                throw new GeminiException(
                        408,
                        "TIMEOUT",
                        "La consulta a Google Gemini superó el tiempo límite de espera (" + (readTimeoutMs / 1000) + "s). Intenta reformular tu consulta de forma más breve.",
                        true,
                        e
                );
            } else {
                logger.error("Error de conexión I/O con Google Gemini API: {}", errorMsg);
                throw new GeminiException(
                        503,
                        "CONNECTION_ERROR",
                        "No se pudo establecer conexión con los servidores de Google Gemini. Verifica la conexión a internet.",
                        true,
                        e
                );
            }

        } catch (GeminiException ge) {
            throw ge;

        } catch (Exception e) {
            boolean isTimeout = esCausaTimeout(e);
            String errorMsg = sanitizarMensaje(e.getMessage());

            if (isTimeout) {
                logger.error("Timeout inesperado con Google Gemini API: {}", errorMsg);
                throw new GeminiException(
                        408,
                        "TIMEOUT",
                        "La consulta a Google Gemini excedió el tiempo límite de respuesta. Por favor intenta nuevamente.",
                        true,
                        e
                );
            }

            logger.error("Excepción inesperada al invocar Google Gemini ({}): {}", e.getClass().getName(), errorMsg);
            throw new GeminiException(
                    500,
                    "GENERAL_ERROR",
                    "Ocurrió un inconveniente al consultar con el asistente inteligente. Por favor intenta en unos momentos.",
                    false,
                    e
            );

        } finally {
            long duracion = System.currentTimeMillis() - inicio;
            logger.info("Ejecución de consulta a Gemini [{}] completada en {} ms", modelo, duracion);
        }
    }

    private boolean esCausaTimeout(Throwable t) {
        Throwable current = t;
        while (current != null) {
            if (current instanceof SocketTimeoutException) {
                return true;
            }
            if (current.getMessage() != null && current.getMessage().toLowerCase().contains("timeout")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * Sanitiza mensajes de error para garantizar que ninguna clave de API se registre en los logs.
     */
    private String sanitizarMensaje(String msg) {
        if (msg == null) return "Sin detalle";
        if (apiKey != null && !apiKey.isBlank()) {
            msg = msg.replace(apiKey.trim(), "[API_KEY_PROTEGIDA]");
        }
        // Expresión regular preventiva para claves tipo AIzaSy...
        return msg.replaceAll("AIzaSy[A-Za-z0-9_-]{33}", "[API_KEY_PROTEGIDA]");
    }
}
