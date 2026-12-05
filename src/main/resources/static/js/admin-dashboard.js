// Dashboard del Administrador (única pantalla de inicio de ADMIN). Solo lee datos que el sistema ya expone.
(() => {
    const { pedir, avisar } = window.AdminUtil;
    const el = (etiqueta, clase, texto) => {
        const e = document.createElement(etiqueta);
        if (clase) e.className = clase;
        if (texto !== undefined) e.textContent = texto;
        return e;
    };
    const poner = (id, texto) => { document.getElementById(id).textContent = texto; };
    const saludo = hora => (hora < 12 ? 'Buenos días' : (hora < 19 ? 'Buenas tardes' : 'Buenas noches'));
    const hace = fecha => {
        const minutos = Math.max(0, Math.round((Date.now() - fecha.getTime()) / 60000));
        if (minutos < 1) return 'Ahora';
        if (minutos < 60) return 'Hace ' + minutos + ' min';
        const horas = Math.round(minutos / 60);
        if (horas < 24) return 'Hace ' + horas + ' h';
        const dias = Math.round(horas / 24);
        return dias === 1 ? 'Ayer' : 'Hace ' + dias + ' días';
    };
    const valor = r => (r.status === 'fulfilled' && Array.isArray(r.value) ? r.value : null);

    const ahora = new Date();
    poner('fechaHoy', ahora.toLocaleDateString('es-PE', { day: '2-digit', month: 'long', year: 'numeric' }));

    const pintarProyectos = proyectos => {
        const caja = document.getElementById('listaProyectos');
        caja.replaceChildren();
        if (!proyectos.length) {
            caja.appendChild(el('div', 'text-secondary text-center py-4', 'No hay proyectos registrados.'));
            return;
        }
        proyectos.slice(0, 5).forEach(p => {
            const fila = el('div', 'project-row');
            const nombre = el('div', 'project-name', p.nombre);
            const clase = p.estado === 'Completado' ? 'text-bg-success'
                : (p.estado === 'Atrasado' ? 'text-bg-danger'
                    : (p.estado === 'En progreso' ? 'text-bg-primary' : 'text-bg-secondary'));
            const estado = el('span', 'badge ms-2 ' + clase, p.estado);
            nombre.appendChild(estado);
            const barra = el('div', 'progress project-progress');
            barra.setAttribute('role', 'progressbar');
            barra.setAttribute('aria-label', 'Progreso de ' + p.nombre);
            barra.setAttribute('aria-valuenow', String(p.progreso));
            barra.setAttribute('aria-valuemin', '0');
            barra.setAttribute('aria-valuemax', '100');
            const relleno = el('div', 'progress-bar');
            relleno.style.width = p.progreso + '%';
            barra.appendChild(relleno);
            fila.append(nombre, barra, el('div', 'project-percentage', p.progreso + '%'));
            caja.appendChild(fila);
        });
    };

    const pintarActividad = eventos => {
        const lista = document.getElementById('listaActividad');
        lista.replaceChildren();
        if (!eventos.length) {
            lista.appendChild(el('li', 'text-secondary text-center py-4', 'Todavía no hay actividad registrada.'));
            return;
        }
        eventos.forEach(e => {
            const item = el('li', 'actividad-item');
            const icono = el('span', 'actividad-icono ' + e.color);
            const i = el('i', 'bi ' + e.icono);
            i.setAttribute('aria-hidden', 'true');
            icono.appendChild(i);
            const texto = el('div', 'min-w-0 flex-grow-1');
            texto.append(el('div', 'fw-medium', e.titulo), el('div', 'small text-secondary text-truncate', e.detalle));
            item.append(icono, texto, el('small', 'text-secondary text-nowrap', hace(e.fecha)));
            lista.appendChild(item);
        });
    };

    (async () => {
        try {
            const cuenta = await window.AdminUtil.cuenta;
            poner('saludo', saludo(ahora.getHours()) + ', ' + cuenta.nombre);
        } catch (error) { /* csrf.js redirige al login si no hay sesión */ }

        const [rUsuarios, rProyectos, rTareas, rInformes, rNotif] = await Promise.allSettled([
            pedir('/api/admin/usuarios/detalle'),
            pedir('/api/miembro3/proyectos'),
            pedir('/api/miembro3/tareas'),
            pedir('/api/informes/historial'),
            pedir('/api/miembro3/notificaciones')
        ]);
        const usuarios = valor(rUsuarios);
        const proyectos = valor(rProyectos);
        const tareas = valor(rTareas);
        const informes = valor(rInformes) || [];
        const notificaciones = valor(rNotif) || [];
        if (!usuarios || !proyectos || !tareas) {
            avisar('No se pudo cargar parte del resumen. Recarga la página para intentarlo de nuevo.', true);
        }

        if (usuarios) {
            const delMes = usuarios.filter(u => {
                const f = u.fechaRegistro ? new Date(u.fechaRegistro) : null;
                return f && f.getMonth() === ahora.getMonth() && f.getFullYear() === ahora.getFullYear();
            }).length;
            poner('kUsuarios', usuarios.length);
            poner('kUsuariosNota', delMes ? '+' + delMes + ' este mes' : 'Sin nuevos usuarios este mes');
        }
        if (proyectos) {
            poner('kProyectos', proyectos.filter(p => p.estado === 'En progreso').length);
            poner('kProyectosNota', 'de ' + proyectos.length + ' proyectos registrados');
            pintarProyectos(proyectos);
        }
        if (tareas) {
            poner('kTareas', tareas.filter(t => t.estado === 'En progreso').length);
            poner('kTareasNota', tareas.filter(t => t.estado === 'Completada').length
                + ' completadas de ' + tareas.length);
        }
        poner('kReportes', informes.length);
        poner('kReportesNota', informes.length ? 'Último: ' + informes[0].nombre : 'Aún no se generan reportes');

        const eventos = [];
        (usuarios || []).forEach(u => {
            if (u.fechaRegistro) eventos.push({ fecha: new Date(u.fechaRegistro), icono: 'bi-person-plus', color: 'act-azul',
                titulo: 'Nuevo usuario registrado', detalle: u.nombre + ' se registró en el sistema' });
        });
        informes.forEach(h => {
            if (h.fecha) eventos.push({ fecha: new Date(h.fecha), icono: 'bi-file-earmark-text', color: 'act-morado',
                titulo: 'Reporte generado', detalle: h.nombre + (h.usuario ? ' · ' + h.usuario : '') });
        });
        notificaciones.forEach(n => {
            if (n.fecha) eventos.push({ fecha: new Date(n.fecha), icono: 'bi-bell', color: 'act-naranja',
                titulo: n.titulo, detalle: n.mensaje });
        });
        eventos.sort((a, b) => b.fecha - a.fecha);
        pintarActividad(eventos.slice(0, 6));
    })();
})();