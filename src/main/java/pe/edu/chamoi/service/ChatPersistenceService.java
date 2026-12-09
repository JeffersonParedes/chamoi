package pe.edu.chamoi.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.chamoi.dto.response.MensajeChatDTO;
import pe.edu.chamoi.model.MensajeChat;
import pe.edu.chamoi.model.Usuario;
import pe.edu.chamoi.model.enums.TipoMensaje;
import pe.edu.chamoi.repository.MensajeChatRepository;
import pe.edu.chamoi.repository.UsuarioRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Servicio encargado exclusivamente de la persistencia transaccional del módulo de chat.
 * Al aislar las transacciones en este servicio independiente, se garantiza que la conexión
 * a la base de datos se abra y cierre de inmediato, evitando mantener transacciones abiertas
 * durante la llamada HTTP externa a Google Gemini.
 */
@Service
public class ChatPersistenceService {

    private final MensajeChatRepository mensajeChatRepository;
    private final UsuarioRepository usuarioRepository;

    public ChatPersistenceService(MensajeChatRepository mensajeChatRepository,
                                  UsuarioRepository usuarioRepository) {
        this.mensajeChatRepository = mensajeChatRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Guarda el mensaje enviado por el usuario en una transacción independiente.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public MensajeChat guardarMensajeUsuario(Long usuarioId, String contenido) {
        Usuario usuario = obtenerUsuario(usuarioId);
        MensajeChat mensajeUsuario = MensajeChat.builder()
                .usuario(usuario)
                .tipoMensaje(TipoMensaje.USUARIO)
                .contenido(contenido.trim())
                .modeloIa(null)
                .fechaEnvio(LocalDateTime.now())
                .build();
        return mensajeChatRepository.save(mensajeUsuario);
    }

    /**
     * Guarda la respuesta generada por el asistente en otra transacción independiente.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public MensajeChat guardarMensajeAsistente(Long usuarioId, String contenido, String modeloIa) {
        Usuario usuario = obtenerUsuario(usuarioId);
        MensajeChat mensajeAsistente = MensajeChat.builder()
                .usuario(usuario)
                .tipoMensaje(TipoMensaje.ASISTENTE)
                .contenido(contenido.trim())
                .modeloIa(modeloIa)
                .fechaEnvio(LocalDateTime.now())
                .build();
        return mensajeChatRepository.save(mensajeAsistente);
    }

    /**
     * Recupera los turnos conversacionales previos excluyendo el mensaje actual.
     */
    @Transactional(readOnly = true)
    public List<MensajeChat> obtenerHistorialPrevio(Long usuarioId, Long excluirMensajeId, int maxTurnos) {
        List<MensajeChat> ultimosDesc = mensajeChatRepository.findTop20ByUsuarioIdOrderByFechaEnvioDesc(usuarioId);
        List<MensajeChat> historial = new ArrayList<>();
        if (ultimosDesc != null) {
            for (MensajeChat m : ultimosDesc) {
                if (excluirMensajeId == null || !m.getId().equals(excluirMensajeId)) {
                    historial.add(m);
                }
            }
            Collections.reverse(historial);
            if (historial.size() > maxTurnos) {
                historial = historial.subList(historial.size() - maxTurnos, historial.size());
            }
        }
        return historial;
    }

    /**
     * Retorna todo el historial del usuario formateado en DTOs para la API.
     */
    @Transactional(readOnly = true)
    public List<MensajeChatDTO> obtenerHistorial(Long usuarioId) {
        if (usuarioId == null) {
            return Collections.emptyList();
        }
        List<MensajeChat> lista = mensajeChatRepository.findByUsuarioIdOrderByFechaEnvioAsc(usuarioId);
        List<MensajeChatDTO> dtos = new ArrayList<>();
        for (MensajeChat m : lista) {
            dtos.add(new MensajeChatDTO(
                    m.getId(),
                    m.getTipoMensaje() != null ? m.getTipoMensaje().name() : "USUARIO",
                    m.getContenido(),
                    m.getModeloIa(),
                    m.getFechaEnvio()
            ));
        }
        return dtos;
    }

    /**
     * Limpia la conversación del usuario en una transacción dedicada.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void limpiarHistorial(Long usuarioId) {
        if (usuarioId == null) return;
        List<MensajeChat> lista = mensajeChatRepository.findByUsuarioIdOrderByFechaEnvioAsc(usuarioId);
        if (!lista.isEmpty()) {
            mensajeChatRepository.deleteAll(lista);
        }
    }

    /**
     * Recupera el usuario por ID en modo lectura.
     */
    @Transactional(readOnly = true)
    public Usuario obtenerUsuario(Long usuarioId) {
        if (usuarioId == null) {
            throw new IllegalArgumentException("El ID de usuario no puede ser nulo");
        }
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + usuarioId));
        if (usuario.getRol() != null) {
            // Inicializar explícitamente el proxy dentro de la sesión activa
            usuario.getRol().getNombre();
        }
        return usuario;
    }
}
