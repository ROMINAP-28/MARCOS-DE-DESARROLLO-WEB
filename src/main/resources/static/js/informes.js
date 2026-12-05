// Informes y reportes: filtros, indicadores, gráficos, tabla y exportación real a PDF y Excel.
// Requiere Vue, Chart.js, jsPDF + jsPDF-AutoTable y ExcelJS (se cargan antes en reportes.html).
(() => {
    if (typeof Vue === 'undefined' || !document.getElementById('informesApp')) return;

    // Cambia aquí el nombre de la empresa que aparece en el encabezado del PDF y del Excel.
    const EMPRESA = 'GestiónPro';

    const TIPOS = [
        { id: 'avance', nombre: 'Avance de proyectos', icono: 'bi-kanban' },
        { id: 'tareas', nombre: 'Tareas', icono: 'bi-list-check' },
        { id: 'equipo', nombre: 'Participación del equipo', icono: 'bi-people' },
        { id: 'recursos', nombre: 'Recursos', icono: 'bi-box-seam' },
        { id: 'estadistico', nombre: 'Estadístico general', icono: 'bi-pie-chart' },
        { id: 'historial', nombre: 'Historial de reportes', icono: 'bi-clock-history' }
    ];
    const COLORES = { Pendiente: '#f59e0b', 'En progreso': '#3b82f6', Completada: '#10b981', Vencidas: '#ef4444' };
    const PALETA = ['#3b82f6', '#10b981', '#f59e0b', '#8b5cf6', '#ef4444', '#14b8a6', '#ec4899', '#64748b'];

    const fecha = valor => {
        if (!valor) return '—';
        const [a, m, d] = String(valor).slice(0, 10).split('-');
        return `${d}/${m}/${a}`;
    };
    const fechaHora = valor => {
        if (!valor) return '—';
        const f = new Date(valor);
        return Number.isNaN(f.getTime()) ? String(valor)
            : f.toLocaleString('es-PE', { dateStyle: 'short', timeStyle: 'short' });
    };
    const nombreArchivo = (tipo, extension) => {
        const ahora = new Date();
        const p = n => String(n).padStart(2, '0');
        return `informe-${tipo}-${ahora.getFullYear()}${p(ahora.getMonth() + 1)}${p(ahora.getDate())}-`
            + `${p(ahora.getHours())}${p(ahora.getMinutes())}.${extension}`;
    };
    const descargar = (blob, nombre) => {
        const url = URL.createObjectURL(blob);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = nombre;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
    };

    Vue.createApp({
        data() {
            return {
                tipos: TIPOS,
                filtros: { tipo: 'avance', idProyecto: '', fechaDesde: '', fechaHasta: '' },
                proyectos: [],
                datos: null,
                historial: [],
                usuario: '',
                cargando: false,
                exportando: '',
                error: '',
                aviso: '',
                aplicados: null
            };
        },
        computed: {
            esHistorial() { return this.filtros.tipo === 'historial'; },
            nombreTipo() { return (TIPOS.find(t => t.id === this.filtros.tipo) || {}).nombre || ''; },
            filtrosTexto() { return this.textoFiltros(this.aplicados || this.filtros); },
            kpis() {
                const k = this.datos && this.datos.kpis;
                if (!k) return [];
                return [
                    { etiqueta: 'Total de proyectos', valor: k.totalProyectos, icono: 'bi-kanban', clase: 'icon-blue' },
                    { etiqueta: 'Total de tareas', valor: k.totalTareas, icono: 'bi-list-task', clase: 'icon-purple' },
                    { etiqueta: 'Tareas completadas', valor: k.tareasCompletadas, icono: 'bi-check2-circle', clase: 'icon-green' },
                    { etiqueta: 'Tareas pendientes', valor: k.tareasPendientes, icono: 'bi-hourglass-split', clase: 'icon-orange' },
                    { etiqueta: 'Tareas vencidas', valor: k.tareasVencidas, icono: 'bi-exclamation-triangle', clase: 'icon-red' }
                ];
            },
            tabla() {
                if (this.esHistorial) {
                    return {
                        columnas: ['Reporte', 'Usuario', 'Fecha y hora', 'Proyecto', 'Formato'],
                        filas: this.historial.map(h => [h.nombre, h.usuario, fechaHora(h.fecha), h.proyecto, h.formato])
                    };
                }
                const d = this.datos;
                if (!d || !d.kpis) return { columnas: [], filas: [] };
                switch (this.filtros.tipo) {
                    case 'avance': return {
                        columnas: ['Proyecto', 'Responsable', 'Inicio', 'Fin', 'Avance %', 'Estado', 'Tareas'],
                        filas: d.proyectos.map(p => [p.nombre, p.responsable, fecha(p.fechaInicio), fecha(p.fechaFin),
                            p.avance, p.estado, p.tareasTotales])
                    };
                    case 'tareas': return {
                        columnas: ['Tarea', 'Proyecto', 'Responsable', 'Prioridad', 'Estado', 'Fecha límite', 'Vencida'],
                        filas: d.tareas.map(t => [t.nombre, t.proyecto, t.responsable, t.prioridad || '—', t.estado,
                            fecha(t.fechaFin), t.vencida ? 'Sí' : 'No'])
                    };
                    case 'equipo': return {
                        columnas: ['Integrante', 'Especialidad', 'Proyectos', 'Tareas asignadas', 'Completadas', 'Cumplimiento %'],
                        filas: d.equipo.map(e => [e.nombre, e.especialidad, e.proyectosAsignados, e.tareasAsignadas,
                            e.tareasCompletadas, e.cumplimiento])
                    };
                    case 'recursos': return {
                        columnas: ['Recurso', 'Tipo', 'Proyecto', 'Cantidad asignada', 'Estado'],
                        filas: d.recursos.map(r => [r.nombre, r.tipo, r.proyecto, r.cantidad, r.estado])
                    };
                    default: return {
                        columnas: ['Indicador', 'Valor'],
                        filas: [
                            ['Total de proyectos', d.kpis.totalProyectos],
                            ['Proyectos activos', d.kpis.proyectosActivos],
                            ['Proyectos finalizados', d.kpis.proyectosFinalizados],
                            ['Total de tareas', d.kpis.totalTareas],
                            ['Tareas completadas', d.kpis.tareasCompletadas],
                            ['Tareas pendientes', d.kpis.tareasPendientes],
                            ['Tareas en progreso', d.kpis.tareasEnProgreso],
                            ['Tareas vencidas', d.kpis.tareasVencidas],
                            ['% de tareas completadas', d.kpis.porcentajeCompletadas + '%']
                        ]
                    };
                }
            },
            hayDatos() { return this.tabla.filas.length > 0; }
        },
        mounted() {
            this.graficos = {};
            this.cargarUsuario();
            this.cargarProyectos();
            this.consultar();
            this.alActualizar = () => { if (!this.esHistorial) this.consultar(true); };
            window.addEventListener('gestion:actualizado', this.alActualizar);
        },
        beforeUnmount() {
            window.removeEventListener('gestion:actualizado', this.alActualizar);
            Object.values(this.graficos).forEach(g => g && g.destroy());
        },
        methods: {
            async pedir(url, opciones) {
                const r = await fetch(url, opciones);
                if (!r.ok) {
                    const e = await r.json().catch(() => ({}));
                    throw new Error(e.mensaje || 'No se pudo consultar el servidor.');
                }
                return r.json();
            },
            async cargarUsuario() {
                try {
                    const cuenta = await this.pedir('/api/auth/yo');
                    this.usuario = (cuenta && cuenta.nombre) || '';
                } catch (e) { /* se conserva vacío */ }
            },
            async cargarProyectos() {
                try { this.proyectos = await this.pedir('/api/miembro3/proyectos'); }
                catch (e) { this.proyectos = []; }
            },
            textoFiltros(f) {
                const proyecto = f.idProyecto
                    ? ((this.proyectos.find(p => p.id === Number(f.idProyecto)) || {}).nombre || 'Proyecto #' + f.idProyecto)
                    : 'Todos los proyectos';
                const periodo = f.fechaDesde || f.fechaHasta
                    ? `${f.fechaDesde ? fecha(f.fechaDesde) : 'inicio'} al ${f.fechaHasta ? fecha(f.fechaHasta) : 'hoy'}`
                    : 'Sin límite de fechas';
                const tipo = (TIPOS.find(t => t.id === f.tipo) || {}).nombre || f.tipo;
                return `Tipo: ${tipo} | Proyecto: ${proyecto} | Periodo: ${periodo}`;
            },
            cuerpo() {
                return JSON.stringify({
                    idProyecto: this.filtros.idProyecto ? Number(this.filtros.idProyecto) : null,
                    fechaDesde: this.filtros.fechaDesde || null,
                    fechaHasta: this.filtros.fechaHasta || null
                });
            },
            async consultar(silencioso) {
                this.error = '';
                this.aviso = '';
                if (this.filtros.fechaDesde && this.filtros.fechaHasta
                        && this.filtros.fechaDesde > this.filtros.fechaHasta) {
                    this.error = 'La fecha inicial no puede ser posterior a la final.';
                    return;
                }
                if (!silencioso) this.cargando = true;
                try {
                    if (this.esHistorial) {
                        this.historial = await this.pedir('/api/informes/historial');
                    } else {
                        this.datos = await this.pedir('/api/informes/datos', {
                            method: 'POST', headers: { 'Content-Type': 'application/json' }, body: this.cuerpo()
                        });
                    }
                    this.aplicados = { ...this.filtros };
                } catch (e) {
                    this.error = e.message;
                    if (!this.esHistorial) this.datos = null;
                } finally {
                    this.cargando = false;
                }
                await this.$nextTick();
                this.dibujar();
            },
            limpiar() {
                this.filtros = { tipo: this.filtros.tipo, idProyecto: '', fechaDesde: '', fechaHasta: '' };
                this.consultar();
            },
            cambiarTipo(id) {
                this.filtros.tipo = id;
                this.consultar();
            },
            dibujar() {
                Object.values(this.graficos).forEach(g => g && g.destroy());
                this.graficos = {};
                const d = this.datos;
                if (this.esHistorial || !d || typeof Chart === 'undefined') return;
                const crear = (id, config) => {
                    const lienzo = document.getElementById(id);
                    if (lienzo) this.graficos[id] = new Chart(lienzo, config);
                };
                const opciones = { responsive: true, maintainAspectRatio: false, animation: false,
                    plugins: { legend: { position: 'bottom' } } };
                const k = d.kpis;
                crear('graficoEstados', { type: 'doughnut', data: {
                    labels: ['Pendiente', 'En progreso', 'Completada'],
                    datasets: [{ data: [k.tareasPendientes, k.tareasEnProgreso, k.tareasCompletadas],
                        backgroundColor: [COLORES.Pendiente, COLORES['En progreso'], COLORES.Completada] }] },
                    options: opciones });
                const barras = (etiquetas, valores, titulo, maximo) => ({ type: 'bar', data: {
                    labels: etiquetas, datasets: [{ label: titulo, data: valores,
                        backgroundColor: etiquetas.map((_, i) => PALETA[i % PALETA.length]) }] },
                    options: { ...opciones, plugins: { legend: { display: false } },
                        scales: { y: { beginAtZero: true, ...(maximo ? { max: maximo } : {}) } } } });
                crear('graficoAvance', barras(d.proyectos.map(p => p.nombre), d.proyectos.map(p => p.avance),
                    'Avance %', 100));
                crear('graficoEquipo', barras(d.equipo.map(e => e.nombre), d.equipo.map(e => e.cumplimiento),
                    'Cumplimiento %', 100));
                const porTipo = {};
                d.recursos.forEach(r => { porTipo[r.tipo] = (porTipo[r.tipo] || 0) + r.cantidad; });
                crear('graficoRecursos', barras(Object.keys(porTipo), Object.values(porTipo), 'Cantidad asignada'));
            },
            imagenGrafico(id) {
                const lienzo = document.getElementById(id);
                if (!lienzo || !this.graficos[id]) return null;
                // Fondo blanco: sin él el PNG sale transparente y se ve negro en algunos visores.
                const copia = document.createElement('canvas');
                copia.width = lienzo.width;
                copia.height = lienzo.height;
                const ctx = copia.getContext('2d');
                ctx.fillStyle = '#ffffff';
                ctx.fillRect(0, 0, copia.width, copia.height);
                ctx.drawImage(lienzo, 0, 0);
                return { data: copia.toDataURL('image/png'), ancho: copia.width, alto: copia.height };
            },
            async registrarDescarga(formato) {
                try {
                    await this.pedir('/api/informes/historial', {
                        method: 'POST', headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({ tipo: this.filtros.tipo === 'historial' ? 'estadistico' : this.filtros.tipo,
                            idProyecto: this.filtros.idProyecto ? Number(this.filtros.idProyecto) : null,
                            formato, filtros: this.cuerpo() })
                    });
                    this.historial = await this.pedir('/api/informes/historial');
                } catch (e) { /* el archivo ya se descargó; el historial es secundario */ }
            },
            async exportarPDF(registrar = true) {
                if (!this.hayDatos && !this.esHistorial) { this.error = 'No hay datos para exportar.'; return; }
                if (!window.jspdf) { this.error = 'No se cargó la librería de PDF. Revisa tu conexión.'; return; }
                this.exportando = 'PDF';
                try {
                    const { jsPDF } = window.jspdf;
                    const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' });
                    const ancho = doc.internal.pageSize.getWidth();
                    const alto = doc.internal.pageSize.getHeight();
                    const margen = 40;
                    const titulo = this.esHistorial ? 'Historial de reportes generados'
                        : 'Informe de ' + this.nombreTipo.toLowerCase();

                    doc.setFillColor(23, 43, 77);
                    doc.rect(0, 0, ancho, 62, 'F');
                    doc.setTextColor(255, 255, 255);
                    doc.setFont('helvetica', 'bold');
                    doc.setFontSize(18);
                    doc.text(EMPRESA, margen, 28);
                    doc.setFontSize(12);
                    doc.setFont('helvetica', 'normal');
                    doc.text(titulo, margen, 48);

                    doc.setTextColor(40, 40, 40);
                    doc.setFontSize(9.5);
                    const ahora = new Date().toLocaleString('es-PE', { dateStyle: 'long', timeStyle: 'short' });
                    doc.text(`Fecha de generación: ${ahora}`, margen, 84);
                    doc.text(`Generado por: ${this.usuario || '—'}`, margen, 98);
                    const lineas = doc.splitTextToSize('Filtros aplicados: ' + this.filtrosTexto, ancho - margen * 2);
                    doc.text(lineas, margen, 112);
                    let y = 112 + lineas.length * 12 + 8;

                    if (!this.esHistorial && this.datos) {
                        const k = this.datos.kpis;
                        doc.autoTable({
                            startY: y, margin: { left: margen, right: margen },
                            head: [['Proyectos', 'Tareas', 'Completadas', 'Pendientes', 'En progreso', 'Vencidas', '% completadas']],
                            body: [[k.totalProyectos, k.totalTareas, k.tareasCompletadas, k.tareasPendientes,
                                k.tareasEnProgreso, k.tareasVencidas, k.porcentajeCompletadas + '%']],
                            theme: 'grid', styles: { fontSize: 9, halign: 'center' },
                            headStyles: { fillColor: [59, 130, 246] }
                        });
                        y = doc.lastAutoTable.finalY + 14;

                        const ids = this.filtros.tipo === 'estadistico'
                            ? ['graficoEstados', 'graficoAvance', 'graficoEquipo', 'graficoRecursos']
                            : { avance: ['graficoAvance', 'graficoEstados'], tareas: ['graficoEstados'],
                                equipo: ['graficoEquipo'], recursos: ['graficoRecursos'] }[this.filtros.tipo] || [];
                        const imagenes = ids.map(id => this.imagenGrafico(id)).filter(Boolean);
                        if (imagenes.length) {
                            const porFila = Math.min(imagenes.length, 2);
                            const anchoImg = (ancho - margen * 2 - 20 * (porFila - 1)) / porFila;
                            const altoImg = Math.min(anchoImg * 0.5, 190);
                            for (let i = 0; i < imagenes.length; i += porFila) {
                                if (y + altoImg > alto - 50) { doc.addPage(); y = margen; }
                                for (let j = 0; j < porFila && i + j < imagenes.length; j++) {
                                    doc.addImage(imagenes[i + j].data, 'PNG', margen + j * (anchoImg + 20), y, anchoImg, altoImg);
                                }
                                y += altoImg + 12;
                            }
                        }
                    }
                    if (y > alto - 120) { doc.addPage(); y = margen; }
                    doc.autoTable({
                        startY: y, margin: { left: margen, right: margen, bottom: 40 },
                        head: [this.tabla.columnas], body: this.tabla.filas.map(f => f.map(c => String(c ?? ''))),
                        theme: 'striped', styles: { fontSize: 8.5, cellPadding: 4 },
                        headStyles: { fillColor: [23, 43, 77] }
                    });

                    const paginas = doc.getNumberOfPages();
                    for (let i = 1; i <= paginas; i++) {
                        doc.setPage(i);
                        doc.setFontSize(8.5);
                        doc.setTextColor(110, 110, 110);
                        doc.text(`${EMPRESA} · ${titulo}`, margen, alto - 18);
                        doc.text(`Página ${i} de ${paginas}`, ancho - margen, alto - 18, { align: 'right' });
                    }
                    doc.save(nombreArchivo(this.filtros.tipo, 'pdf'));
                    if (registrar) await this.registrarDescarga('PDF');
                } catch (e) {
                    this.error = 'No se pudo generar el PDF: ' + e.message;
                } finally {
                    this.exportando = '';
                }
            },
            async exportarExcel(registrar = true) {
                if (!this.hayDatos && !this.esHistorial) { this.error = 'No hay datos para exportar.'; return; }
                if (typeof ExcelJS === 'undefined') { this.error = 'No se cargó la librería de Excel. Revisa tu conexión.'; return; }
                this.exportando = 'Excel';
                try {
                    const libro = new ExcelJS.Workbook();
                    libro.creator = this.usuario || EMPRESA;
                    libro.created = new Date();
                    const hoja = (nombre, columnas, filas, anchos) => {
                        const h = libro.addWorksheet(nombre, { views: [{ state: 'frozen', ySplit: 1 }] });
                        h.addRow(columnas);
                        filas.forEach(f => h.addRow(f));
                        const cab = h.getRow(1);
                        cab.font = { bold: true, color: { argb: 'FFFFFFFF' } };
                        cab.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF172B4D' } };
                        cab.alignment = { vertical: 'middle' };
                        columnas.forEach((c, i) => { h.getColumn(i + 1).width = (anchos && anchos[i]) || Math.max(14, c.length + 4); });
                        h.autoFilter = { from: { row: 1, column: 1 }, to: { row: 1, column: columnas.length } };
                        return h;
                    };
                    const resumen = libro.addWorksheet('Resumen');
                    resumen.getColumn(1).width = 28;
                    resumen.getColumn(2).width = 70;
                    resumen.addRow([EMPRESA]).font = { bold: true, size: 16 };
                    resumen.addRow([this.esHistorial ? 'Historial de reportes generados' : 'Informe de ' + this.nombreTipo.toLowerCase()])
                        .font = { bold: true, size: 12 };
                    resumen.addRow([]);
                    resumen.addRow(['Fecha de generación', new Date().toLocaleString('es-PE')]);
                    resumen.addRow(['Generado por', this.usuario || '—']);
                    resumen.addRow(['Filtros aplicados', this.filtrosTexto]);
                    if (!this.esHistorial && this.datos) {
                        resumen.addRow([]);
                        const cab = resumen.addRow(['Indicador', 'Valor']);
                        cab.font = { bold: true };
                        const k = this.datos.kpis;
                        [['Total de proyectos', k.totalProyectos], ['Proyectos activos', k.proyectosActivos],
                            ['Proyectos finalizados', k.proyectosFinalizados], ['Total de tareas', k.totalTareas],
                            ['Tareas completadas', k.tareasCompletadas], ['Tareas pendientes', k.tareasPendientes],
                            ['Tareas en progreso', k.tareasEnProgreso], ['Tareas vencidas', k.tareasVencidas],
                            ['% de tareas completadas', k.porcentajeCompletadas]].forEach(f => resumen.addRow(f));
                    }
                    const d = this.datos;
                    if (this.esHistorial) {
                        hoja('Historial', this.tabla.columnas, this.tabla.filas, [34, 24, 20, 30, 12]);
                    } else if (this.filtros.tipo === 'avance') {
                        hoja('Proyectos', this.tabla.columnas, d.proyectos.map(p => [p.nombre, p.responsable,
                            p.fechaInicio || '', p.fechaFin || '', p.avance, p.estado, p.tareasTotales]), [32, 24, 14, 14, 12, 16, 10]);
                    } else if (this.filtros.tipo === 'tareas') {
                        hoja('Tareas', this.tabla.columnas, d.tareas.map(t => [t.nombre, t.proyecto, t.responsable,
                            t.prioridad || '', t.estado, t.fechaFin || '', t.vencida ? 'Sí' : 'No']), [34, 28, 24, 12, 14, 14, 10]);
                    } else if (this.filtros.tipo === 'equipo') {
                        hoja('Equipo', this.tabla.columnas, this.tabla.filas, [28, 28, 12, 18, 14, 16]);
                    } else if (this.filtros.tipo === 'recursos') {
                        hoja('Recursos', this.tabla.columnas, this.tabla.filas, [30, 20, 28, 18, 22]);
                    } else {
                        hoja('Proyectos', ['Proyecto', 'Responsable', 'Inicio', 'Fin', 'Avance %', 'Estado', 'Tareas'],
                            d.proyectos.map(p => [p.nombre, p.responsable, p.fechaInicio || '', p.fechaFin || '',
                                p.avance, p.estado, p.tareasTotales]), [32, 24, 14, 14, 12, 16, 10]);
                        hoja('Tareas', ['Tarea', 'Proyecto', 'Responsable', 'Prioridad', 'Estado', 'Fecha límite', 'Vencida'],
                            d.tareas.map(t => [t.nombre, t.proyecto, t.responsable, t.prioridad || '', t.estado,
                                t.fechaFin || '', t.vencida ? 'Sí' : 'No']), [34, 28, 24, 12, 14, 14, 10]);
                        hoja('Equipo', ['Integrante', 'Especialidad', 'Proyectos', 'Tareas asignadas', 'Completadas',
                            'Cumplimiento %'], d.equipo.map(e => [e.nombre, e.especialidad, e.proyectosAsignados,
                            e.tareasAsignadas, e.tareasCompletadas, e.cumplimiento]), [28, 28, 12, 18, 14, 16]);
                        hoja('Recursos', ['Recurso', 'Tipo', 'Proyecto', 'Cantidad asignada', 'Estado'],
                            d.recursos.map(r => [r.nombre, r.tipo, r.proyecto, r.cantidad, r.estado]), [30, 20, 28, 18, 22]);
                    }
                    const buffer = await libro.xlsx.writeBuffer();
                    descargar(new Blob([buffer], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }),
                        nombreArchivo(this.filtros.tipo, 'xlsx'));
                    if (registrar) await this.registrarDescarga('Excel');
                } catch (e) {
                    this.error = 'No se pudo generar el Excel: ' + e.message;
                } finally {
                    this.exportando = '';
                }
            },
            // Vuelve a descargar un informe del historial con los mismos filtros.
            async redescargar(item) {
                let guardados = {};
                try { guardados = JSON.parse(item.filtros || '{}'); } catch (e) { guardados = {}; }
                this.filtros = { tipo: item.tipo, idProyecto: guardados.idProyecto || '',
                    fechaDesde: guardados.fechaDesde || '', fechaHasta: guardados.fechaHasta || '' };
                await this.consultar();
                if (this.error) return;
                if (item.formato === 'Excel') await this.exportarExcel(false);
                else await this.exportarPDF(false);
                this.aviso = `Se volvió a descargar «${item.nombre}» (${item.formato}).`;
            },
            formatoFecha: fechaHora
        }
    }).mount('#informesApp');
})();