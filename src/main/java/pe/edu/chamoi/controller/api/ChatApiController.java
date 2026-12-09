package pe.edu.chamoi.controller.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pe.edu.chamoi.dto.request.ChatRequestDTO;
import pe.edu.chamoi.dto.response.ChatResponseDTO;
import pe.edu.chamoi.dto.response.MensajeChatDTO;
import pe.edu.chamoi.security.CustomUserDetails;
import pe.edu.chamoi.service.ChatService;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@PreAuthorize("hasAnyRole('AGRICULTOR', 'PESCADOR', 'ADMIN')")
public class ChatApiController {

    private final ChatService chatService;

    public ChatApiController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/mensaje")
    public ResponseEntity<ChatResponseDTO> enviarMensaje(@Valid @RequestBody ChatRequestDTO request,
                                                         HttpServletRequest httpRequest,
                                                         Authentication authentication) {
        Long usuarioId = obtenerUsuarioId(authentication);
        String ip = obtenerIpCliente(httpRequest);
        ChatResponseDTO respuesta = chatService.procesarMensaje(usuarioId, request.getMensaje(), ip);
        return ResponseEntity.ok(respuesta);
    }

    @GetMapping("/historial")
    public ResponseEntity<List<MensajeChatDTO>> obtenerHistorial(Authentication authentication) {
        Long usuarioId = obtenerUsuarioId(authentication);
        List<MensajeChatDTO> historial = chatService.obtenerHistorial(usuarioId);
        return ResponseEntity.ok(historial);
    }

    @PostMapping("/limpiar")
    public ResponseEntity<Map<String, String>> limpiarHistorial(Authentication authentication) {
        Long usuarioId = obtenerUsuarioId(authentication);
        chatService.limpiarHistorial(usuarioId);
        return ResponseEntity.ok(Collections.singletonMap("mensaje", "Historial de conversación reiniciado con éxito"));
    }

    private Long obtenerUsuarioId(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails cud) {
            return cud.getUsuario().getId();
        }
        throw new IllegalStateException("Usuario no autenticado");
    }

    private String obtenerIpCliente(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) {
            return xf.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "127.0.0.1";
    }
}
