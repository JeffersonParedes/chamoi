/**
 * CHAMOI - Script de Interacción para el Asistente Inteligente (Fase 7: Gemini IA)
 * Optimizado con timeouts de red, prevención de doble envío, gestión de errores claros y renderizado rápido.
 */
document.addEventListener('DOMContentLoaded', function () {

    // ==========================================
    // 1. CONFIGURACIÓN Y PREGUNTAS POR ROL
    // ==========================================
    const PREGUNTAS_RECOMENDADAS = {
        AGRICULTOR: [
            "¿Cómo puedo prevenir plagas en mi cultivo según la temporada actual?",
            "¿Qué recomendaciones me das según mi último análisis registrado?",
            "¿Qué técnicas de riego optimizan el uso de agua en mi tipo de suelo?",
            "¿Cuáles son los nutrientes clave para la etapa de desarrollo de mi cultivo?"
        ],
        PESCADOR: [
            "¿Cuáles son las condiciones del mar recomendadas para mi faena?",
            "¿Qué especies tienen regulaciones o vedas vigentes en el litoral peruano?",
            "¿Qué recomendaciones me das según mi último análisis pesquero?",
            "¿Cómo optimizar la conservación de la captura a bordo según mi embarcación?"
        ],
        ADMIN: [
            "¿Cómo asesora el asistente inteligente a los agricultores y pescadores?",
            "¿Qué factores evalúa el motor de análisis agro-pesquero?",
            "¿Cuáles son las directivas técnicas de SENASA e IMARPE aplicadas en CHAMOI?"
        ]
    };

    // Obtener CSRF Token y Header
    function getCsrfInfo() {
        const tokenMeta = document.querySelector('meta[name="_csrf"]');
        const headerMeta = document.querySelector('meta[name="_csrf_header"]');
        return {
            token: tokenMeta ? tokenMeta.getAttribute('content') : '',
            header: headerMeta ? headerMeta.getAttribute('content') : 'X-CSRF-TOKEN'
        };
    }

    // Formateador simple de texto con soporte básico de markdown
    function formatMessageContent(text) {
        if (!text) return '';
        let escaped = text
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;');

        // Negrita: **texto**
        escaped = escaped.replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>');
        // Cursiva: *texto*
        escaped = escaped.replace(/\*(.*?)\*/g, '<em>$1</em>');
        // Código en línea: `codigo`
        escaped = escaped.replace(/`([^`]+)`/g, '<code>$1</code>');

        // Líneas y listas
        const lines = escaped.split('\n');
        let html = '';
        let inList = false;

        for (let i = 0; i < lines.length; i++) {
            let line = lines[i].trim();
            if (line.startsWith('- ') || line.startsWith('* ')) {
                if (!inList) {
                    html += '<ul>';
                    inList = true;
                }
                html += '<li>' + line.substring(2) + '</li>';
            } else {
                if (inList) {
                    html += '</ul>';
                    inList = false;
                }
                if (line.length > 0) {
                    html += '<p>' + line + '</p>';
                }
            }
        }
        if (inList) {
            html += '</ul>';
        }
        return html;
    }

    // ==========================================
    // 2. WIDGET FLOTANTE
    // ==========================================
    const widgetRoot = document.getElementById('chamoi-chat-widget');
    const toggleBtn = document.getElementById('chamoi-chat-toggle-btn');
    const drawer = document.getElementById('chamoi-chat-drawer');
    const minimizeBtn = document.getElementById('chamoi-chat-minimize-btn');
    const widgetForm = document.getElementById('chamoi-chat-form');
    const widgetInput = document.getElementById('chamoi-chat-input');
    const widgetSendBtn = document.getElementById('chamoi-chat-send-btn');
    const widgetMessages = document.getElementById('chamoi-chat-messages');
    const widgetTyping = document.getElementById('chamoi-chat-typing');
    const widgetChipsContainer = document.getElementById('chamoi-chat-chips');

    let widgetHistoryLoaded = false;
    let isWidgetBusy = false;

    if (widgetRoot && toggleBtn && drawer) {
        const userRole = (widgetRoot.getAttribute('data-rol') || 'AGRICULTOR').toUpperCase();

        // Cargar Chips sugeridos
        if (widgetChipsContainer) {
            const list = PREGUNTAS_RECOMENDADAS[userRole] || PREGUNTAS_RECOMENDADAS.AGRICULTOR;
            widgetChipsContainer.innerHTML = '';
            list.forEach(pregunta => {
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'chat-chip-btn';
                btn.textContent = pregunta;
                btn.addEventListener('click', function () {
                    if (isWidgetBusy) return;
                    if (widgetInput) {
                        widgetInput.value = pregunta;
                        enviarMensajeWidget();
                    }
                });
                widgetChipsContainer.appendChild(btn);
            });
        }

        // Abrir / Cerrar Drawer
        toggleBtn.addEventListener('click', function () {
            drawer.classList.toggle('chamoi-chat-hidden');
            if (!drawer.classList.contains('chamoi-chat-hidden')) {
                if (!widgetHistoryLoaded) {
                    cargarHistorial(widgetMessages);
                    widgetHistoryLoaded = true;
                }
                setTimeout(() => {
                    if (widgetInput) widgetInput.focus();
                    scrollBottom(widgetMessages);
                }, 100);
            }
        });

        if (minimizeBtn) {
            minimizeBtn.addEventListener('click', function () {
                drawer.classList.add('chamoi-chat-hidden');
            });
        }

        // Enviar con Form
        if (widgetForm) {
            widgetForm.addEventListener('submit', function (e) {
                e.preventDefault();
                enviarMensajeWidget();
            });
        }

        // Enter para enviar, Shift+Enter para nueva línea
        if (widgetInput) {
            widgetInput.addEventListener('keydown', function (e) {
                if (e.key === 'Enter' && !e.shiftKey) {
                    e.preventDefault();
                    enviarMensajeWidget();
                }
            });
        }

        function enviarMensajeWidget() {
            if (isWidgetBusy || !widgetInput) return;
            const texto = widgetInput.value.trim();
            if (!texto) return;

            isWidgetBusy = true;
            widgetInput.value = '';
            widgetInput.disabled = true;
            if (widgetSendBtn) widgetSendBtn.disabled = true;

            // Render bubble usuario
            agregarBurbuja(widgetMessages, 'USUARIO', texto, 'Tú', new Date());
            if (widgetTyping) widgetTyping.classList.remove('chamoi-chat-hidden');
            scrollBottom(widgetMessages);

            hacerPeticionMensaje(texto, 25000)
                .then(data => {
                    if (widgetTyping) widgetTyping.classList.add('chamoi-chat-hidden');
                    if (data.error) {
                        agregarBurbuja(widgetMessages, 'ERROR', data.mensajeError || 'Ocurrió un error al procesar la respuesta.', 'Aviso', new Date());
                    } else {
                        agregarBurbuja(widgetMessages, 'ASISTENTE', data.contenido, 'CHAMOI', new Date(data.fechaEnvio || Date.now()));
                    }
                    scrollBottom(widgetMessages);
                })
                .catch(err => {
                    if (widgetTyping) widgetTyping.classList.add('chamoi-chat-hidden');
                    console.error('Error al enviar consulta:', err);
                    agregarBurbuja(widgetMessages, 'ERROR', err.message || 'No se pudo conectar con el servidor. Verifica tu conexión.', 'Error de Conexión', new Date());
                    scrollBottom(widgetMessages);
                })
                .finally(() => {
                    isWidgetBusy = false;
                    widgetInput.disabled = false;
                    if (widgetSendBtn) widgetSendBtn.disabled = false;
                    widgetInput.focus();
                });
        }
    }

    // ==========================================
    // 3. PÁGINA COMPLETA (/agricultor/chat o /pescador/chat)
    // ==========================================
    const fullMessages = document.getElementById('asistente-full-messages');
    const fullForm = document.getElementById('asistente-full-form');
    const fullInput = document.getElementById('asistente-full-input');
    const fullSendBtn = document.getElementById('asistente-full-send-btn');
    const fullTyping = document.getElementById('asistente-full-typing');
    const fullChips = document.getElementById('asistente-page-chips');
    const btnLimpiar = document.getElementById('btn-limpiar-chat');

    let isFullBusy = false;

    if (fullMessages) {
        const userRole = (fullMessages.getAttribute('data-rol') || 'AGRICULTOR').toUpperCase();

        // Llenar chips de la página
        if (fullChips) {
            const list = PREGUNTAS_RECOMENDADAS[userRole] || PREGUNTAS_RECOMENDADAS.AGRICULTOR;
            fullChips.innerHTML = '';
            list.forEach(pregunta => {
                const btn = document.createElement('button');
                btn.type = 'button';
                btn.className = 'chat-chip-btn text-start w-100';
                btn.textContent = '💬 ' + pregunta;
                btn.addEventListener('click', function () {
                    if (isFullBusy) return;
                    if (fullInput) {
                        fullInput.value = pregunta;
                        enviarMensajeFull();
                    }
                });
                fullChips.appendChild(btn);
            });
        }

        // Cargar historial
        cargarHistorial(fullMessages);

        if (fullForm) {
            fullForm.addEventListener('submit', function (e) {
                e.preventDefault();
                enviarMensajeFull();
            });
        }

        if (fullInput) {
            fullInput.addEventListener('keydown', function (e) {
                if (e.key === 'Enter' && !e.shiftKey) {
                    e.preventDefault();
                    enviarMensajeFull();
                }
            });
        }

        if (btnLimpiar) {
            btnLimpiar.addEventListener('click', function () {
                if (isFullBusy) return;
                if (!confirm('¿Estás seguro de que deseas reiniciar la conversación actual?')) {
                    return;
                }
                const csrf = getCsrfInfo();
                const headers = { 'Content-Type': 'application/json' };
                if (csrf.token) headers[csrf.header] = csrf.token;

                btnLimpiar.disabled = true;

                fetch('/api/chat/limpiar', {
                    method: 'POST',
                    headers: headers
                })
                .then(res => res.json())
                .then(() => {
                    fullMessages.innerHTML = `
                        <div class="chat-bubble chat-bubble-assistant">
                            <div class="chat-bubble-sender"><span>🌱🐟</span> CHAMOI</div>
                            <div class="chat-bubble-content">Conversación reiniciada. ¿En qué puedo orientarte hoy?</div>
                            <div class="chat-bubble-time">Ahora</div>
                        </div>`;
                })
                .catch(err => console.error('Error al reiniciar chat:', err))
                .finally(() => {
                    btnLimpiar.disabled = false;
                });
            });
        }

        function enviarMensajeFull() {
            if (isFullBusy || !fullInput) return;
            const texto = fullInput.value.trim();
            if (!texto) return;

            isFullBusy = true;
            fullInput.value = '';
            fullInput.disabled = true;
            if (fullSendBtn) fullSendBtn.disabled = true;

            agregarBurbuja(fullMessages, 'USUARIO', texto, 'Tú', new Date());
            if (fullTyping) fullTyping.classList.remove('chamoi-chat-hidden');
            scrollBottom(fullMessages);

            hacerPeticionMensaje(texto, 25000)
                .then(data => {
                    if (fullTyping) fullTyping.classList.add('chamoi-chat-hidden');
                    if (data.error) {
                        agregarBurbuja(fullMessages, 'ERROR', data.mensajeError || 'Ocurrió un error al procesar la respuesta.', 'Aviso', new Date());
                    } else {
                        agregarBurbuja(fullMessages, 'ASISTENTE', data.contenido, 'CHAMOI', new Date(data.fechaEnvio || Date.now()));
                    }
                    scrollBottom(fullMessages);
                })
                .catch(err => {
                    if (fullTyping) fullTyping.classList.add('chamoi-chat-hidden');
                    console.error('Error al enviar consulta:', err);
                    agregarBurbuja(fullMessages, 'ERROR', err.message || 'No se pudo conectar con el servidor. Verifica tu conexión.', 'Error de Conexión', new Date());
                    scrollBottom(fullMessages);
                })
                .finally(() => {
                    isFullBusy = false;
                    fullInput.disabled = false;
                    if (fullSendBtn) fullSendBtn.disabled = false;
                    fullInput.focus();
                });
        }
    }

    // ==========================================
    // 4. FUNCIONES COMUNES
    // ==========================================
    function hacerPeticionMensaje(mensaje, timeoutMs = 25000) {
        const csrf = getCsrfInfo();
        const headers = { 'Content-Type': 'application/json' };
        if (csrf.token) headers[csrf.header] = csrf.token;

        const controller = new AbortController();
        const timeoutId = setTimeout(() => controller.abort(), timeoutMs);

        return fetch('/api/chat/mensaje', {
            method: 'POST',
            headers: headers,
            body: JSON.stringify({ mensaje: mensaje }),
            signal: controller.signal
        })
        .then(res => {
            clearTimeout(timeoutId);
            if (!res.ok) {
                throw new Error('Error en el servidor (HTTP ' + res.status + ')');
            }
            return res.json();
        })
        .catch(err => {
            clearTimeout(timeoutId);
            if (err.name === 'AbortError') {
                throw new Error('La consulta superó el tiempo máximo de espera (25s). Por favor intenta formular una pregunta más puntual.');
            }
            throw err;
        });
    }

    function cargarHistorial(container) {
        if (!container) return;
        fetch('/api/chat/historial')
            .then(res => {
                if (!res.ok) throw new Error('Error al obtener historial: ' + res.status);
                return res.json();
            })
            .then(historial => {
                if (Array.isArray(historial) && historial.length > 0) {
                    historial.forEach(m => {
                        const remitente = (m.tipoMensaje === 'USUARIO') ? 'Tú' : 'CHAMOI';
                        agregarBurbuja(container, m.tipoMensaje, m.contenido, remitente, new Date(m.fechaEnvio));
                    });
                    scrollBottom(container);
                }
            })
            .catch(err => {
                console.warn('No se pudo cargar historial de chat:', err);
            });
    }

    function agregarBurbuja(container, tipo, contenido, remitente, fecha) {
        if (!container) return;
        const bubble = document.createElement('div');
        const isUser = (tipo === 'USUARIO');
        const isError = (tipo === 'ERROR');

        if (isUser) {
            bubble.className = 'chat-bubble chat-bubble-user';
        } else if (isError) {
            bubble.className = 'chat-bubble chat-bubble-error';
        } else {
            bubble.className = 'chat-bubble chat-bubble-assistant';
        }

        let senderSpan;
        if (isUser) {
            senderSpan = remitente;
        } else if (isError) {
            senderSpan = `<span>⚠️</span> ${remitente}`;
        } else {
            senderSpan = `<span>🌱🐟</span> ${remitente}`;
        }

        const horaStr = fecha ? new Intl.DateTimeFormat('es-PE', { hour: '2-digit', minute: '2-digit' }).format(fecha) : '';

        bubble.innerHTML = `
            <div class="chat-bubble-sender">${senderSpan}</div>
            <div class="chat-bubble-content">${formatMessageContent(contenido)}</div>
            <div class="chat-bubble-time">${horaStr}</div>
        `;

        container.appendChild(bubble);
    }

    function scrollBottom(elem) {
        if (!elem) return;
        elem.scrollTop = elem.scrollHeight;
    }
});
