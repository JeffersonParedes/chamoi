/**
 * CHAMOI - Visualización de Gráficos con Chart.js (Fase 6: Dashboard + Alertas)
 */
document.addEventListener('DOMContentLoaded', function () {
    const chartInstances = {};

    function destroyChart(canvasId) {
        if (chartInstances[canvasId]) {
            chartInstances[canvasId].destroy();
            delete chartInstances[canvasId];
        }
    }

    // ==========================================
    // 1. DASHBOARD AGRICULTOR
    // ==========================================
    const canvasEvolucionAgri = document.getElementById('chartEvolucionAgricultor');
    const canvasRiesgosAgri = document.getElementById('chartRiesgosAgricultor');

    if (canvasEvolucionAgri) {
        cargarEvolucion('agricultor', '30d', 'chartEvolucionAgricultor');

        // Botones de filtro de periodo
        const periodBtns = document.querySelectorAll('.periodo-btn[data-tipo="agricultor"]');
        periodBtns.forEach(btn => {
            btn.addEventListener('click', function () {
                periodBtns.forEach(b => b.classList.remove('active'));
                this.classList.add('active');
                const periodo = this.getAttribute('data-periodo');
                cargarEvolucion('agricultor', periodo, 'chartEvolucionAgricultor');
            });
        });
    }

    if (canvasRiesgosAgri) {
        cargarRiesgos('agricultor', 'chartRiesgosAgricultor');
    }

    // ==========================================
    // 2. DASHBOARD PESCADOR
    // ==========================================
    const canvasEvolucionPesca = document.getElementById('chartEvolucionPescador');
    const canvasRiesgosPesca = document.getElementById('chartRiesgosPescador');

    if (canvasEvolucionPesca) {
        cargarEvolucion('pescador', '30d', 'chartEvolucionPescador');

        const periodBtns = document.querySelectorAll('.periodo-btn[data-tipo="pescador"]');
        periodBtns.forEach(btn => {
            btn.addEventListener('click', function () {
                periodBtns.forEach(b => b.classList.remove('active'));
                this.classList.add('active');
                const periodo = this.getAttribute('data-periodo');
                cargarEvolucion('pescador', periodo, 'chartEvolucionPescador');
            });
        });
    }

    if (canvasRiesgosPesca) {
        cargarRiesgos('pescador', 'chartRiesgosPescador');
    }

    // ==========================================
    // 3. DASHBOARD ADMINISTRADOR
    // ==========================================
    const canvasUsuariosAdmin = document.getElementById('chartUsuariosAdmin');
    if (canvasUsuariosAdmin) {
        cargarUsuariosAdmin('chartUsuariosAdmin');
    }

    const canvasActividadAdmin = document.getElementById('chartActividadAdmin');
    if (canvasActividadAdmin) {
        cargarActividadAdmin('chartActividadAdmin');
    }

    // ==========================================
    // FUNCIONES AUXILIARES DE CARGA Y RENDERIZADO
    // ==========================================

    function cargarEvolucion(rol, periodo, canvasId) {
        const url = `/api/dashboard/${rol}/evolucion?periodo=${periodo}`;
        fetch(url)
            .then(res => {
                if (!res.ok) throw new Error('Error HTTP: ' + res.status);
                return res.json();
            })
            .then(data => {
                renderGraficoEvolucion(canvasId, rol, data);
            })
            .catch(err => {
                console.error(`Error al cargar evolución (${rol}):`, err);
            });
    }

    function renderGraficoEvolucion(canvasId, rol, data) {
        const canvas = document.getElementById(canvasId);
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        destroyChart(canvasId);

        const isAgri = (rol === 'agricultor');
        const borderColor = isAgri ? '#16843F' : '#2563EB';
        const backgroundColor = isAgri ? 'rgba(22, 132, 63, 0.12)' : 'rgba(37, 99, 235, 0.12)';
        const pointColor = borderColor;

        chartInstances[canvasId] = new Chart(ctx, {
            type: 'line',
            data: {
                labels: data.labels,
                datasets: [{
                    label: 'Cantidad de Análisis',
                    data: data.valores,
                    borderColor: borderColor,
                    backgroundColor: backgroundColor,
                    borderWidth: 2.5,
                    fill: true,
                    tension: 0.35,
                    pointBackgroundColor: pointColor,
                    pointRadius: 3,
                    pointHoverRadius: 6
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: { display: false },
                    tooltip: {
                        callbacks: {
                            label: function (context) {
                                return `Análisis: ${context.parsed.y}`;
                            }
                        }
                    }
                },
                scales: {
                    x: {
                        grid: { display: false },
                        ticks: {
                            font: { size: 11 },
                            maxRotation: 45,
                            autoSkip: true,
                            maxTicksLimit: 12
                        }
                    },
                    y: {
                        beginAtZero: true,
                        ticks: {
                            stepSize: 1,
                            precision: 0,
                            font: { size: 11 }
                        },
                        grid: { color: '#f1f5f9' }
                    }
                }
            }
        });
    }

    function cargarRiesgos(rol, canvasId) {
        const url = `/api/dashboard/${rol}/riesgos`;
        fetch(url)
            .then(res => {
                if (!res.ok) throw new Error('Error HTTP: ' + res.status);
                return res.json();
            })
            .then(data => {
                renderGraficoRiesgos(canvasId, data);
            })
            .catch(err => {
                console.error(`Error al cargar distribución de riesgos (${rol}):`, err);
            });
    }

    function renderGraficoRiesgos(canvasId, data) {
        const canvas = document.getElementById(canvasId);
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        destroyChart(canvasId);

        const total = data.valores.reduce((acc, curr) => acc + curr, 0);

        if (total === 0) {
            // Estado vacío elegante
            chartInstances[canvasId] = new Chart(ctx, {
                type: 'doughnut',
                data: {
                    labels: ['Sin análisis registrados'],
                    datasets: [{
                        data: [1],
                        backgroundColor: ['#e2e8f0'],
                        borderWidth: 0
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: { position: 'bottom' },
                        tooltip: { enabled: false }
                    },
                    cutout: '70%'
                }
            });
            return;
        }

        // Colores: BAJO (verde), MEDIO (naranja), ALTO (rojo)
        const colores = ['#10b981', '#f59e0b', '#dc2626'];

        chartInstances[canvasId] = new Chart(ctx, {
            type: 'doughnut',
            data: {
                labels: data.labels,
                datasets: [{
                    data: data.valores,
                    backgroundColor: colores,
                    hoverOffset: 4,
                    borderWidth: 2,
                    borderColor: '#ffffff'
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: {
                        position: 'bottom',
                        labels: {
                            boxWidth: 12,
                            padding: 12,
                            font: { size: 12 }
                        }
                    },
                    tooltip: {
                        callbacks: {
                            label: function (context) {
                                const val = context.parsed;
                                const pct = total > 0 ? Math.round((val / total) * 100) : 0;
                                return ` ${context.label}: ${val} (${pct}%)`;
                            }
                        }
                    }
                },
                cutout: '65%'
            }
        });
    }

    function cargarUsuariosAdmin(canvasId) {
        const url = '/api/dashboard/admin/usuarios';
        fetch(url)
            .then(res => {
                if (!res.ok) throw new Error('Error HTTP: ' + res.status);
                return res.json();
            })
            .then(data => {
                renderGraficoUsuariosAdmin(canvasId, data);
            })
            .catch(err => {
                console.error('Error al cargar distribución de usuarios admin:', err);
            });
    }

    function renderGraficoUsuariosAdmin(canvasId, data) {
        const canvas = document.getElementById(canvasId);
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        destroyChart(canvasId);

        const total = data.valores.reduce((acc, curr) => acc + curr, 0);
        // Colores: Admin (morado), Agricultores (verde), Pescadores (azul)
        const colores = ['#7C3AED', '#16843F', '#2563EB'];

        chartInstances[canvasId] = new Chart(ctx, {
            type: 'doughnut',
            data: {
                labels: data.labels,
                datasets: [{
                    data: data.valores,
                    backgroundColor: colores,
                    hoverOffset: 4,
                    borderWidth: 2,
                    borderColor: '#ffffff'
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: {
                        position: 'bottom',
                        labels: {
                            boxWidth: 12,
                            padding: 12,
                            font: { size: 12 }
                        }
                    },
                    tooltip: {
                        callbacks: {
                            label: function (context) {
                                const val = context.parsed;
                                const pct = total > 0 ? Math.round((val / total) * 100) : 0;
                                return ` ${context.label}: ${val} (${pct}%)`;
                            }
                        }
                    }
                },
                cutout: '65%'
            }
        });
    }

    function cargarActividadAdmin(canvasId) {
        const url = '/api/dashboard/admin/actividad';
        fetch(url)
            .then(res => {
                if (!res.ok) throw new Error('Error HTTP: ' + res.status);
                return res.json();
            })
            .then(data => {
                renderGraficoActividadAdmin(canvasId, data);
            })
            .catch(err => {
                console.error('Error al cargar distribución de actividad admin:', err);
            });
    }

    function renderGraficoActividadAdmin(canvasId, data) {
        const canvas = document.getElementById(canvasId);
        if (!canvas) return;
        const ctx = canvas.getContext('2d');
        destroyChart(canvasId);

        const total = data.valores.reduce((acc, curr) => acc + curr, 0);
        // Colores de identidad: AGRICULTOR (verde), PESCADOR (azul).
        const colores = ['#16843F', '#2563EB'];

        if (total === 0) {
            chartInstances[canvasId] = new Chart(ctx, {
                type: 'doughnut',
                data: {
                    labels: ['Sin análisis registrados'],
                    datasets: [{
                        data: [1],
                        backgroundColor: ['#e2e8f0'],
                        borderWidth: 0
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: { position: 'bottom' },
                        tooltip: { enabled: false }
                    },
                    cutout: '65%'
                }
            });
            return;
        }

        chartInstances[canvasId] = new Chart(ctx, {
            type: 'doughnut',
            data: {
                labels: data.labels,
                datasets: [{
                    data: data.valores,
                    backgroundColor: colores,
                    hoverOffset: 4,
                    borderWidth: 2,
                    borderColor: '#ffffff'
                }]
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                plugins: {
                    legend: {
                        position: 'bottom',
                        labels: {
                            boxWidth: 12,
                            padding: 12,
                            font: { size: 12 }
                        }
                    },
                    tooltip: {
                        callbacks: {
                            label: function (context) {
                                const val = context.parsed;
                                const pct = total > 0 ? Math.round((val / total) * 100) : 0;
                                return ` ${context.label}: ${val} (${pct}%)`;
                            }
                        }
                    }
                },
                cutout: '65%'
            }
        });
    }
});
