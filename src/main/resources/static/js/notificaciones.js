// Campana de notificaciones: contador, lista, filtro por tipo, marcar leída(s), eliminar
// y avisos emergentes en tiempo real (llegan por el WebSocket de avisos-tiempo-real.js).
(() => {
    if (window.__gestionNotificaciones) return; 
    window.__gestionNotificaciones = true;
    const API = '/api/miembro3/notificaciones';
    const TIPOS = {
        NUEVA_ASIGNACION: ['Nueva asignación', 'bi-person-check'],
        TAREA_POR_VENCER: ['Tarea próxima a vencer', 'bi-alarm'],
        TAREA_VENCIDA: ['Tarea vencida', 'bi-exclamation-triangle'],
        CAMBIO_ESTADO: ['Cambio de estado', 'bi-arrow-repeat'],
        NUEVO_PROYECTO: ['Nuevo proyecto', 'bi-folder-plus'],
        PROYECTO_MODIFICADO: ['Modificación de proyecto', 'bi-pencil-square'],
        RECURSO_ASIGNADO: ['Recursos asignados', 'bi-box-seam']
    };
    window.GestionNotificaciones = { TIPOS };

    const el = (tag, clase, texto) => {
        const e = document.createElement(tag);
        if (clase) e.className = clase;
        if (texto !== undefined) e.textContent = texto;
        return e;
    };
    const fechaHora = valor => {
        const f = new Date(valor);
        return Number.isNaN(f.getTime()) ? '' : f.toLocaleString('es-PE', { dateStyle: 'short', timeStyle: 'short' });
    };
    const pedir = async (url, opciones) => {
        const r = await fetch(url, opciones);
        if (!r.ok) throw new Error('Error ' + r.status);
        return r.status === 204 ? null : r.json();
    };

    // Rol visible en el menú lateral (Administrador / Líder de proyecto / Usuario).
    const pintarRol = async () => {
        const etiquetas = document.querySelectorAll('[data-rol-usuario]');
        if (!etiquetas.length) return;
        try {
            const perfil = await pedir('/api/auth/perfil');
            if (perfil && perfil.rolEtiqueta) etiquetas.forEach(e => { e.textContent = perfil.rolEtiqueta; });
        } catch (e) { /* se conserva el texto por defecto */ }
    };

    const actualizarInsignias = total => {
        document.querySelectorAll('[data-contador-notificaciones]').forEach(b => {
            b.textContent = total > 99 ? '99+' : String(total);
            b.hidden = total <= 0;
        });
        const c = document.getElementById('campanaContador');
        if (c) { c.textContent = total > 99 ? '99+' : String(total); c.hidden = total <= 0; }
        window.dispatchEvent(new CustomEvent('gestion:contador', { detail: { total } }));
    };
    const refrescarContador = async () => {
        try { actualizarInsignias((await pedir(API + '/contador')).noLeidas); } catch (e) { /* sin sesión */ }
    };

    const montarCampana = () => {
        if (document.getElementById('campana')) return;
        const raiz = el('div', 'campana');
        raiz.id = 'campana';
        const boton = el('button', 'campana-boton');
        boton.type = 'button';
        boton.setAttribute('aria-label', 'Notificaciones');
        boton.setAttribute('aria-expanded', 'false');
        boton.innerHTML = '<i class="bi bi-bell" aria-hidden="true"></i>';
        const contador = el('span', 'campana-contador', '0');
        contador.id = 'campanaContador';
        contador.hidden = true;
        boton.appendChild(contador);

        const panel = el('div', 'campana-panel');
        panel.hidden = true;
        const cab = el('div', 'campana-cab');
        cab.appendChild(el('strong', '', 'Notificaciones'));
        const todas = el('button', 'btn btn-link btn-sm p-0', 'Marcar todas como leídas');
        todas.type = 'button';
        cab.appendChild(todas);
        const filtroCaja = el('div', 'campana-filtro');
        const filtro = el('select', 'form-select form-select-sm');
        filtro.setAttribute('aria-label', 'Filtrar por tipo');
        filtro.appendChild(new Option('Todos los tipos', ''));
        Object.entries(TIPOS).forEach(([k, v]) => filtro.appendChild(new Option(v[0], k)));
        filtroCaja.appendChild(filtro);
        const lista = el('ul', 'campana-lista');
        const pie = el('div', 'campana-pie');
        const enlace = el('a', '', 'Ver historial completo');
        enlace.href = '/notificaciones';
        pie.appendChild(enlace);
        panel.append(cab, filtroCaja, lista, pie);
        raiz.append(boton, panel);
        document.body.appendChild(raiz);

        const cargar = async () => {
            let datos = [];
            try { datos = await pedir(API + (filtro.value ? '?tipo=' + encodeURIComponent(filtro.value) : '')); }
            catch (e) { datos = []; }
            lista.replaceChildren();
            if (!datos.length) { lista.appendChild(el('li', 'campana-vacia', 'No tienes notificaciones.')); return; }
            datos.slice(0, 15).forEach(n => {
                const [nombre, icono] = TIPOS[n.tipo] || [n.titulo || 'Aviso', 'bi-bell'];
                const li = el('li', 'notif-item' + (n.leida ? '' : ' no-leida'));
                const ic = el('div', 'notif-icono');
                ic.innerHTML = `<i class="bi ${icono}" aria-hidden="true"></i>`;
                const cuerpo = el('div', 'notif-cuerpo');
                cuerpo.append(el('div', 'notif-titulo', n.titulo || nombre), el('div', 'notif-texto', n.mensaje),
                    el('div', 'notif-fecha', fechaHora(n.fecha)));
                const acc = el('div', 'notif-acciones');
                if (!n.leida) {
                    const l = el('button', '', '');
                    l.type = 'button'; l.title = 'Marcar como leída'; l.setAttribute('aria-label', 'Marcar como leída');
                    l.innerHTML = '<i class="bi bi-check2"></i>';
                    l.addEventListener('click', async () => { await pedir(`${API}/${n.id}/leida`, { method: 'PATCH' }); await cargar(); refrescarContador(); });
                    acc.appendChild(l);
                }
                const x = el('button', '', '');
                x.type = 'button'; x.title = 'Eliminar'; x.setAttribute('aria-label', 'Eliminar notificación');
                x.innerHTML = '<i class="bi bi-trash"></i>';
                x.addEventListener('click', async () => { await pedir(`${API}/${n.id}`, { method: 'DELETE' }); await cargar(); refrescarContador(); });
                acc.appendChild(x);
                li.append(ic, cuerpo, acc);
                lista.appendChild(li);
            });
        };
        const abrir = abierto => {
            panel.hidden = !abierto;
            boton.setAttribute('aria-expanded', String(abierto));
            if (abierto) cargar();
        };
        boton.addEventListener('click', () => abrir(panel.hidden));
        document.addEventListener('click', e => { if (!raiz.contains(e.target)) abrir(false); });
        document.addEventListener('keydown', e => { if (e.key === 'Escape') abrir(false); });
        filtro.addEventListener('change', cargar);
        todas.addEventListener('click', async () => { await pedir(API + '/leidas', { method: 'PATCH' }); await cargar(); refrescarContador(); });
        window.addEventListener('gestion:notificacion', () => { if (!panel.hidden) cargar(); });
    };

    // Aviso emergente cuando llega una notificación nueva por WebSocket.
    const mostrarToast = aviso => {
        let zona = document.getElementById('notifToasts');
        if (!zona) { zona = el('div', 'notif-toast-zona'); zona.id = 'notifToasts'; zona.setAttribute('aria-live', 'polite'); document.body.appendChild(zona); }
        const t = el('div', 'notif-toast');
        t.setAttribute('role', 'status');
        t.append(el('strong', '', aviso.titulo || (TIPOS[aviso.categoria] || ['Notificación'])[0]), el('span', '', aviso.mensaje || ''));
        zona.appendChild(t);
        window.setTimeout(() => t.remove(), 7000);
    };

    const iniciar = () => {
        montarCampana();
        pintarRol();
        refrescarContador();
        window.addEventListener('gestion:notificacion', e => {
            refrescarContador();
            const a = e.detail || {};
            // La asignación ya muestra su propio aviso en avisos-tiempo-real.js.
            if (a.categoria !== 'NUEVA_ASIGNACION' && a.mensaje) mostrarToast(a);
        });
        window.addEventListener('gestion:contador-actualizar', refrescarContador);
        window.setInterval(refrescarContador, 60000);
        document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'visible') refrescarContador(); });
    };
    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', iniciar); else iniciar();
})();