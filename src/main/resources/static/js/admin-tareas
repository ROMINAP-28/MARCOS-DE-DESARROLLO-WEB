// Tareas del sistema (solo ADMIN; el servidor también lo exige en cada petición).
(() => {
    const { pedir, json, iniciales, avisar } = window.AdminUtil;
    const cuerpo = document.getElementById('tablaTareas');
    if (!cuerpo) return;

    const TAM = 8; // tareas por página
    const PROGRESO = { Pendiente: 0, 'En progreso': 50, Completada: 100 };
    const ESTADOS = ['Pendiente', 'En progreso', 'Completada'];
    const CLASE_ESTADO = { Pendiente: 'status-pending', 'En progreso': 'status-progress', Completada: 'status-done' };
    const CLASE_PUNTO = { Pendiente: 'dot-pending', 'En progreso': 'dot-progress', Completada: 'dot-done' };
    const CLASE_PRIORIDAD = { Baja: 'priority-low', Media: 'priority-medium', Alta: 'priority-high', Urgente: 'priority-urgent' };

    const modal = new bootstrap.Modal(document.getElementById('modalTarea'));
    const modalDetalle = new bootstrap.Modal(document.getElementById('modalDetalleTarea'));
    const form = document.getElementById('formTarea');
    const errorForm = document.getElementById('errorTarea');
    const btnGuardar = document.getElementById('btnGuardarTarea');
    const $ = id => document.getElementById(id);

    const filtro = {
        texto: $('filtroTexto'), proyecto: $('filtroProyecto'),
        estado: $('filtroEstado'), prioridad: $('filtroPrioridad')
    };
    const campo = {
        id: $('tareaId'), titulo: $('tareaTitulo'), proyecto: $('tareaProyecto'),
        responsable: $('tareaResponsable'), inicio: $('tareaInicio'), fin: $('tareaFin'),
        estado: $('tareaEstado'), prioridad: $('tareaPrioridad'), descripcion: $('tareaDescripcion')
    };

    let tareas = [];
    let proyectos = [];
    let participaciones = [];
    let aplicado = { texto: '', proyecto: '', estado: '', prioridad: '' }; // filtros tras pulsar «Buscar»
    let pagina = 1;
    let enEdicion = null; // tarea que se está editando (null al crear)
    let vista = 'tabla'; // 'tabla', 'kanban' o 'calendario'
    let fechaCalendario = new Date();
    const DIAS_SEMANA = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'];
    let tareaArrastrada = null;

    // ---------- utilidades ----------
    const el = (etiqueta, clase, texto) => {
        const e = document.createElement(etiqueta);
        if (clase) e.className = clase;
        if (texto !== undefined) e.textContent = texto;
        return e;
    };

    const hoy = () => {
        const d = new Date();
        return [d.getFullYear(), String(d.getMonth() + 1).padStart(2, '0'), String(d.getDate()).padStart(2, '0')].join('-');
    };

    // Las fechas llegan como AAAA-MM-DD; se formatean sin pasar por Date para evitar desfases de zona horaria.
    const formatearFecha = f => {
        if (!f) return '—';
        const p = String(f).slice(0, 10).split('-');
        return p.length === 3 ? `${p[2]}/${p[1]}/${p[0]}` : f;
    };

    const insignia = (texto, clase) => el('span', 'task-badge ' + (clase || ''), texto);

    const boton = (clase, icono, titulo, accion) => {
        const b = el('button', 'btn btn-sm ' + clase);
        b.type = 'button';
        b.title = titulo;
        b.setAttribute('aria-label', titulo);
        const i = el('i', 'bi ' + icono);
        i.setAttribute('aria-hidden', 'true');
        b.appendChild(i);
        b.addEventListener('click', accion);
        return b;
    };

    // ---------- listado ----------
    const filtrada = () => {
        const q = aplicado.texto.toLowerCase();
        return tareas.filter(t =>
            (!q || `${t.nombre} ${t.descripcion || ''} ${t.proyecto} ${t.responsable}`.toLowerCase().includes(q))
            && (!aplicado.proyecto || String(t.idProyecto) === aplicado.proyecto)
            && (!aplicado.estado || t.estado === aplicado.estado)
            && (!aplicado.prioridad || t.prioridad === aplicado.prioridad));
    };

    const contar = estado => tareas.filter(t => t.estado === estado).length;

    const pintarResumen = () => {
        $('totalTareas').textContent = tareas.length;
        $('totalPendientes').textContent = contar('Pendiente');
        $('totalProgreso').textContent = contar('En progreso');
        $('totalCompletadas').textContent = contar('Completada');
    };

    const pintarPaginacion = totalPaginas => {
        const ul = $('paginacion');
        ul.replaceChildren();
        const item = (texto, destino, activo, deshabilitado, etiqueta) => {
            const li = el('li', 'page-item' + (activo ? ' active' : '') + (deshabilitado ? ' disabled' : ''));
            const b = el('button', 'page-link', texto);
            b.type = 'button';
            if (etiqueta) b.setAttribute('aria-label', etiqueta);
            b.addEventListener('click', () => { pagina = destino; pintar(); });
            li.appendChild(b);
            ul.appendChild(li);
        };
        item('‹', pagina - 1, false, pagina === 1, 'Página anterior');
        for (let n = 1; n <= totalPaginas; n += 1) item(String(n), n, n === pagina, false, 'Página ' + n);
        item('›', pagina + 1, false, pagina === totalPaginas, 'Página siguiente');
    };

    const pintar = () => {
        pintarResumen();
        const lista = filtrada();
        $('textoResultados').textContent = `${lista.length} resultado(s)`;
        $('vistaTabla').classList.toggle('active', vista === 'tabla');
        $('vistaKanban').classList.toggle('active', vista === 'kanban');
        $('vistaCalendario').classList.toggle('active', vista === 'calendario');
        $('contenedorTabla').hidden = vista !== 'tabla';
        $('tableroKanban').hidden = vista !== 'kanban';
        $('contenedorCalendario').hidden = vista !== 'calendario';
        if (vista === 'kanban') {
            pintarKanban(lista);
            return;
        }
        if (vista === 'calendario') {
            pintarCalendario(lista);
            return;
        }
        const totalPaginas = Math.max(1, Math.ceil(lista.length / TAM));
        if (pagina > totalPaginas) pagina = totalPaginas;
        const visibles = lista.slice((pagina - 1) * TAM, pagina * TAM);

        cuerpo.replaceChildren();
        visibles.forEach(t => {
            const tr = el('tr');

            const tdTitulo = el('td');
            tdTitulo.appendChild(el('div', 'fw-semibold', t.nombre));
            tr.appendChild(tdTitulo);

            tr.appendChild(el('td', '', t.proyecto));

            const tdResp = el('td', 'text-nowrap');
            tdResp.append(el('span', 'responsible-avatar', iniciales(t.responsable)), t.responsable);
            tr.appendChild(tdResp);

            tr.appendChild(el('td', 'text-nowrap', formatearFecha(t.fechaInicio)));
            tr.appendChild(el('td', 'text-nowrap', formatearFecha(t.fechaFin)));

            const tdEstado = el('td');
            tdEstado.appendChild(insignia(t.estado, CLASE_ESTADO[t.estado]));
            tr.appendChild(tdEstado);

            const tdPrioridad = el('td');
            tdPrioridad.appendChild(insignia(t.prioridad, CLASE_PRIORIDAD[t.prioridad]));
            tr.appendChild(tdPrioridad);

            const tdAcciones = el('td');
            const grupo = el('div', 'btn-group');
            grupo.append(
                boton('btn-outline-secondary', 'bi-eye', 'Ver detalle de ' + t.nombre, () => verDetalle(t)),
                boton('btn-outline-primary', 'bi-pencil', 'Editar ' + t.nombre, () => abrirEdicion(t)),
                boton('btn-outline-danger', 'bi-trash', 'Eliminar ' + t.nombre, () => eliminar(t))
            );
            tdAcciones.appendChild(grupo);
            tr.appendChild(tdAcciones);

            cuerpo.appendChild(tr);
        });

        $('sinResultados').hidden = lista.length > 0;
        $('textoPagina').textContent = lista.length
            ? `Mostrando ${(pagina - 1) * TAM + 1}–${(pagina - 1) * TAM + visibles.length} de ${lista.length} tareas`
            : '';
        pintarPaginacion(totalPaginas);
    };

    // ---------- kanban (igual al de Usuario: arrastra una tarjeta para cambiar su estado) ----------
    const pintarKanban = lista => {
        const tablero = $('tableroKanban');
        tablero.replaceChildren();
        ESTADOS.forEach(estado => {
            const tareasEstado = lista.filter(t => t.estado === estado);
            const columna = el('section', 'kanban-column');
            columna.addEventListener('dragover', e => e.preventDefault());
            columna.addEventListener('drop', e => soltar(e, estado));

            const cabecera = el('header', 'kanban-column-header');
            cabecera.append(
                el('span', 'kanban-status-dot ' + CLASE_PUNTO[estado]),
                el('strong', '', estado),
                el('span', 'kanban-count', String(tareasEstado.length))
            );
            columna.appendChild(cabecera);

            tareasEstado.forEach(t => columna.appendChild(tarjeta(t)));
            if (!tareasEstado.length) columna.appendChild(el('div', 'kanban-empty', 'Arrastra una tarea aquí'));
            tablero.appendChild(columna);
        });
    };

    const tarjeta = t => {
        const card = el('article', 'kanban-card');
        card.draggable = true;
        card.addEventListener('dragstart', e => {
            tareaArrastrada = t.id;
            e.dataTransfer.effectAllowed = 'move';
            e.dataTransfer.setData('text/plain', String(t.id));
        });
        card.addEventListener('dragend', () => { tareaArrastrada = null; });

        // Título y menú de tres puntos
        const arriba = el('div', 'd-flex justify-content-between align-items-start gap-2');
        arriba.appendChild(el('strong', '', t.nombre));
        const menu = el('div', 'dropdown');
        const disparador = el('button', 'btn btn-sm task-menu-button');
        disparador.type = 'button';
        disparador.setAttribute('data-bs-toggle', 'dropdown');
        disparador.setAttribute('aria-label', 'Acciones de tarea');
        disparador.appendChild(el('i', 'bi bi-three-dots'));
        const lista = el('ul', 'dropdown-menu dropdown-menu-end');
        const opcion = (icono, texto, clase, accion) => {
            const li = el('li');
            const b = el('button', 'dropdown-item ' + clase);
            b.type = 'button';
            b.append(el('i', 'bi ' + icono + ' me-2'), texto);
            b.addEventListener('click', accion);
            li.appendChild(b);
            lista.appendChild(li);
        };
        opcion('bi-eye', 'Ver detalle', '', () => verDetalle(t));
        opcion('bi-pencil', 'Editar', '', () => abrirEdicion(t));
        opcion('bi-trash', 'Eliminar', 'text-danger', () => eliminar(t));
        menu.append(disparador, lista);
        arriba.appendChild(menu);
        card.appendChild(arriba);

        card.appendChild(el('p', 'kanban-description', t.descripcion || ''));

        const proyecto = el('div', 'kanban-project');
        proyecto.append(el('i', 'bi bi-folder2 me-1'), t.proyecto);
        card.appendChild(proyecto);

        const pie = el('div', 'd-flex flex-wrap gap-2 align-items-center mt-3');
        const fecha = el('span', 'kanban-date');
        fecha.append(el('i', 'bi bi-calendar-event me-1'), formatearFecha(t.fechaFin));
        pie.append(insignia(t.prioridad, CLASE_PRIORIDAD[t.prioridad]), fecha);
        card.appendChild(pie);

        const responsable = el('div', 'kanban-assignee');
        responsable.append(el('span', 'responsible-avatar', iniciales(t.responsable)), el('small', '', t.responsable));
        card.appendChild(responsable);
        return card;
    };

    const soltar = async (evento, nuevoEstado) => {
        evento.preventDefault();
        const id = Number(evento.dataTransfer.getData('text/plain') || tareaArrastrada);
        tareaArrastrada = null;
        const t = tareas.find(x => Number(x.id) === id);
        if (!t || t.estado === nuevoEstado) return;
        const anterior = t.estado;
        t.estado = nuevoEstado; // se muestra el cambio de inmediato y se revierte si el servidor lo rechaza
        pintar();
        try {
            const guardada = await pedir(`/api/miembro3/tareas/${id}/estado`, json('PATCH', { estado: nuevoEstado }));
            const i = tareas.findIndex(x => Number(x.id) === id);
            if (i !== -1 && guardada) tareas[i] = guardada;
            pintar();
        } catch (e) {
            t.estado = anterior;
            pintar();
            avisar(e.message, true);
        }
    };

    // ---------- calendario (igual al de Usuario: cada tarea aparece en su fecha de fin) ----------
    const fechaTexto = d => [d.getFullYear(), String(d.getMonth() + 1).padStart(2, '0'), String(d.getDate()).padStart(2, '0')].join('-');

    const cambiarMes = cantidad => {
        fechaCalendario = new Date(fechaCalendario.getFullYear(), fechaCalendario.getMonth() + cantidad, 1);
        pintar();
    };

    const pintarCalendario = lista => {
        const cont = $('contenedorCalendario');
        cont.replaceChildren();

        // Encabezado: mes y navegación
        const botonMes = (icono, etiqueta, cantidad) => {
            const b = el('button', 'btn btn-outline-primary btn-sm');
            b.type = 'button';
            b.setAttribute('aria-label', etiqueta);
            b.appendChild(el('i', 'bi ' + icono));
            b.addEventListener('click', () => cambiarMes(cantidad));
            return b;
        };
        const cabecera = el('div', 'calendar-header');
        cabecera.append(
            botonMes('bi-chevron-left', 'Mes anterior', -1),
            el('h3', '', fechaCalendario.toLocaleDateString('es-PE', { month: 'long', year: 'numeric' })),
            botonMes('bi-chevron-right', 'Mes siguiente', 1)
        );
        cont.appendChild(cabecera);

        // Cuadrícula (la semana empieza el lunes)
        const anio = fechaCalendario.getFullYear();
        const mes = fechaCalendario.getMonth();
        const desplazamiento = (new Date(anio, mes, 1).getDay() + 6) % 7;
        const totalDias = Math.ceil((desplazamiento + new Date(anio, mes + 1, 0).getDate()) / 7) * 7;
        const hoyTexto = fechaTexto(new Date());

        const grid = el('div', 'calendar-grid');
        DIAS_SEMANA.forEach(d => grid.appendChild(el('div', 'calendar-weekday', d)));
        for (let i = 0; i < totalDias; i += 1) {
            const fecha = new Date(anio, mes, i - desplazamiento + 1);
            const texto = fechaTexto(fecha);
            const celda = el('div', 'calendar-day'
                + (fecha.getMonth() === mes ? '' : ' other-month')
                + (texto === hoyTexto ? ' today' : ''));
            celda.appendChild(el('span', 'calendar-day-number', String(fecha.getDate())));
            const eventos = el('div', 'calendar-events');
            lista.filter(t => (t.fechaFin || '').slice(0, 10) === texto).forEach(t => {
                const ev = el('div', 'calendar-event ' + (CLASE_ESTADO[t.estado] || ''), t.nombre);
                ev.title = t.nombre;
                ev.addEventListener('click', () => abrirEdicion(t));
                eventos.appendChild(ev);
            });
            celda.appendChild(eventos);
            grid.appendChild(celda);
        }
        cont.appendChild(grid);

        if (!lista.length) {
            const vacio = el('div', 'text-center text-secondary py-2');
            vacio.append(el('i', 'bi bi-calendar-x fs-3 d-block mb-2'), 'No hay tareas para mostrar.');
            cont.appendChild(vacio);
        }
    };

    const llenarFiltroProyectos = () => {
        const actual = filtro.proyecto.value;
        filtro.proyecto.replaceChildren(new Option('Todos los proyectos', ''));
        proyectos.forEach(p => filtro.proyecto.appendChild(new Option(p.nombre, String(p.id))));
        filtro.proyecto.value = proyectos.some(p => String(p.id) === actual) ? actual : '';
    };

    const llenarProyectosFormulario = () => {
        campo.proyecto.replaceChildren(new Option('Selecciona un proyecto', ''));
        proyectos.forEach(p => campo.proyecto.appendChild(new Option(p.nombre, String(p.id))));
    };

    const cargar = async () => {
        try {
            [tareas, proyectos, participaciones] = await Promise.all([
                pedir('/api/admin/tareas'),
                pedir('/api/miembro3/proyectos'),
                pedir('/api/miembro3/participaciones')
            ]);
            llenarFiltroProyectos();
            llenarProyectosFormulario();
            pintar();
        } catch (e) {
            avisar(e.message, true);
        }
    };

    // ---------- formulario crear / editar ----------
    // Solo se permiten hoy o fechas posteriores; al editar se respeta la fecha que la tarea ya tenía.
    const minimo = original => (original && original < hoy() ? original : hoy());

    const actualizarMinimos = () => {
        const minInicio = minimo(enEdicion && enEdicion.fechaInicio);
        const minFin = minimo(enEdicion && enEdicion.fechaFin);
        campo.inicio.min = minInicio;
        campo.fin.min = campo.inicio.value && campo.inicio.value > minFin ? campo.inicio.value : minFin;
    };

    // Responsables = integrantes activos del proyecto elegido (lo mismo que exige el servidor).
    const llenarResponsables = (idProyecto, seleccionado) => {
        campo.responsable.replaceChildren(new Option('Selecciona un responsable', ''));
        participaciones
            .filter(p => String(p.idProyecto) === String(idProyecto) && p.estado === 'Activo')
            .forEach(p => campo.responsable.appendChild(new Option(`${p.nombre} (${p.correo})`, String(p.idUsuario))));
        campo.responsable.value = seleccionado ? String(seleccionado) : '';
    };

    const abrirNueva = () => {
        enEdicion = null;
        form.reset();
        campo.id.value = '';
        campo.inicio.value = hoy();
        campo.estado.value = 'Pendiente';
        llenarResponsables('', null);
        errorForm.textContent = '';
        $('tituloModalTarea').textContent = 'Crear nueva tarea';
        btnGuardar.textContent = 'Guardar tarea';
        actualizarMinimos();
        modal.show();
    };

    const abrirEdicion = t => {
        enEdicion = t;
        form.reset();
        campo.id.value = t.id;
        campo.titulo.value = t.nombre;
        campo.descripcion.value = t.descripcion || '';
        campo.proyecto.value = String(t.idProyecto);
        llenarResponsables(t.idProyecto, t.idResponsable);
        campo.inicio.value = t.fechaInicio ? String(t.fechaInicio).slice(0, 10) : '';
        campo.fin.value = t.fechaFin ? String(t.fechaFin).slice(0, 10) : '';
        campo.estado.value = t.estado;
        campo.prioridad.value = t.prioridad;
        errorForm.textContent = '';
        $('tituloModalTarea').textContent = 'Editar tarea';
        btnGuardar.textContent = 'Guardar cambios';
        actualizarMinimos();
        modal.show();
    };

    campo.proyecto.addEventListener('change', () => llenarResponsables(campo.proyecto.value, null));
    campo.inicio.addEventListener('change', actualizarMinimos);

    form.addEventListener('submit', async evento => {
        evento.preventDefault();
        errorForm.textContent = '';
        const datos = {
            nombre: campo.titulo.value.trim(),
            descripcion: campo.descripcion.value.trim(),
            idProyecto: Number(campo.proyecto.value),
            idResponsable: Number(campo.responsable.value),
            prioridad: campo.prioridad.value,
            estado: campo.estado.value,
            fechaInicio: campo.inicio.value || null,
            fechaFin: campo.fin.value
        };
        if (!datos.nombre) {
            errorForm.textContent = 'Escribe el título de la tarea.';
            return;
        }
        if (datos.fechaInicio && datos.fechaFin < datos.fechaInicio) {
            errorForm.textContent = 'La fecha de fin no puede ser anterior a la fecha de inicio.';
            return;
        }
        const id = campo.id.value;
        btnGuardar.disabled = true;
        try {
            await pedir(id ? `/api/miembro3/tareas/${id}` : '/api/miembro3/tareas',
                json(id ? 'PUT' : 'POST', datos));
            modal.hide();
            avisar(id ? 'Tarea actualizada correctamente.' : 'Tarea creada correctamente.');
            await cargar();
        } catch (e) {
            errorForm.textContent = e.message;
        } finally {
            btnGuardar.disabled = false;
        }
    });

    // ---------- detalle ----------
    const verDetalle = t => {
        $('detTitulo').textContent = t.nombre;
        $('detDescripcion').textContent = t.descripcion || 'Sin descripción.';
        $('detProyecto').textContent = t.proyecto;
        $('detResponsable').textContent = t.responsable;
        $('detInicio').textContent = formatearFecha(t.fechaInicio);
        $('detFin').textContent = formatearFecha(t.fechaFin);
        $('detEstado').replaceChildren(insignia(t.estado, CLASE_ESTADO[t.estado]));
        $('detPrioridad').replaceChildren(insignia(t.prioridad, CLASE_PRIORIDAD[t.prioridad]));

        // El progreso se deduce del estado: Pendiente 0 %, En progreso 50 %, Completada 100 %.
        const avance = PROGRESO[t.estado] ?? 0;
        $('detProgresoBarra').style.width = avance + '%';
        $('detProgresoTexto').textContent = avance + '%';

        const equipo = participaciones.filter(p => p.idProyecto === t.idProyecto && p.estado === 'Activo');
        const cont = $('detMiembros');
        cont.replaceChildren();
        equipo.slice(0, 5).forEach((p, i) => {
            const a = el('span', 'tarea-avatar c' + ((i % 4) + 1), iniciales(p.nombre));
            a.title = p.nombre;
            cont.appendChild(a);
        });
        if (equipo.length > 5) cont.appendChild(el('span', 'tarea-avatar mas', '+' + (equipo.length - 5)));
        if (!equipo.length) cont.appendChild(el('span', 'text-secondary small', 'Sin integrantes activos.'));

        modalDetalle.show();
    };

    // ---------- eliminar ----------
    const eliminar = async t => {
        if (!window.confirm(`¿Eliminar la tarea «${t.nombre}»? Esta acción no se puede deshacer.`)) return;
        try {
            await pedir(`/api/miembro3/tareas/${t.id}`, { method: 'DELETE' });
            avisar('Tarea eliminada correctamente.');
            await cargar();
        } catch (e) {
            avisar(e.message, true);
        }
    };

    // ---------- eventos ----------
    $('btnNuevaTarea').addEventListener('click', abrirNueva);
    $('vistaTabla').addEventListener('click', () => { vista = 'tabla'; pintar(); });
    $('vistaKanban').addEventListener('click', () => { vista = 'kanban'; pintar(); });
    $('vistaCalendario').addEventListener('click', () => { vista = 'calendario'; pintar(); });

    $('formFiltros').addEventListener('submit', evento => {
        evento.preventDefault();
        aplicado = {
            texto: filtro.texto.value.trim(),
            proyecto: filtro.proyecto.value,
            estado: filtro.estado.value,
            prioridad: filtro.prioridad.value
        };
        pagina = 1;
        pintar();
    });

    // Avisos en tiempo real (WebSocket): si otra persona cambia tareas, se recarga la lista.
    window.addEventListener('gestion:actualizado', evento => {
        if (['todos', 'proyectos', 'tareas', 'equipo'].includes(evento.detail?.recurso)) cargar();
    });

    cargar();
})();
