// Usuarios del sistema (solo ADMIN; el servidor también lo exige en cada petición).
(() => {
    const { pedir, json, iniciales, fecha, avisar } = window.AdminUtil;
    const cuerpo = document.getElementById('tablaUsuarios');
    if (!cuerpo) return;
    const TAM = 8; // usuarios por página
    const modal = new bootstrap.Modal(document.getElementById('modalUsuario'));
    const modalDetalle = new bootstrap.Modal(document.getElementById('modalDetalle'));
    const form = document.getElementById('formUsuario');
    const errorForm = document.getElementById('errorUsuario');
    const f = {
        texto: document.getElementById('filtroTexto'),
        rol: document.getElementById('filtroRol'),
        proyecto: document.getElementById('filtroProyecto'),
        estado: document.getElementById('filtroEstado')
    };
    let yo = null;
    let lista = [];
    let pagina = 1;

    // Desde «Roles y permisos» se llega con /admin/usuarios?rol=ADMIN.
    const rolUrl = new URLSearchParams(window.location.search).get('rol');
    if (rolUrl === 'ADMIN' || rolUrl === 'USUARIO') f.rol.value = rolUrl;

    const el = (etiqueta, clase, texto) => {
        const e = document.createElement(etiqueta);
        if (clase) e.className = clase;
        if (texto !== undefined) e.textContent = texto;
        return e;
    };
    const boton = (clase, icono, titulo, accion, deshabilitado) => {
        const b = el('button', 'btn btn-sm ' + clase);
        b.type = 'button';
        b.title = titulo;
        b.setAttribute('aria-label', titulo);
        b.disabled = !!deshabilitado;
        const i = el('i', 'bi ' + icono);
        i.setAttribute('aria-hidden', 'true');
        b.appendChild(i);
        b.addEventListener('click', accion);
        return b;
    };
    const insigniaRol = u => (u.rol === 'ADMIN'
        ? el('span', 'badge rounded-pill text-bg-primary-subtle text-primary', 'Admin')
        : el('span', 'badge rounded-pill text-bg-light border', 'Usuario'));
    const insigniaEstado = u => (u.activo
        ? el('span', 'badge text-bg-success', 'Activo')
        : el('span', 'badge text-bg-secondary', 'Bloqueado'));

    const filtrada = () => {
        const q = f.texto.value.trim().toLowerCase();
        return lista.filter(u =>
            (!q || u.nombre.toLowerCase().includes(q) || u.correo.toLowerCase().includes(q))
            && (!f.rol.value || u.rol === f.rol.value)
            && (!f.proyecto.value || u.proyectos.includes(f.proyecto.value))
            && (!f.estado.value || (f.estado.value === 'Activo') === u.activo));
    };

    const llenarProyectos = () => {
        const actual = f.proyecto.value;
        const nombres = [...new Set(lista.flatMap(u => u.proyectos))].sort((a, b) => a.localeCompare(b));
        f.proyecto.replaceChildren(new Option('Todos los proyectos', ''));
        nombres.forEach(p => f.proyecto.appendChild(new Option(p, p)));
        f.proyecto.value = nombres.includes(actual) ? actual : '';
    };

    const pintarPaginacion = totalPaginas => {
        const ul = document.getElementById('paginacion');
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
        ul.parentElement.hidden = totalPaginas <= 1;
    };

    const pintar = () => {
        const visibles = filtrada();
        const totalPaginas = Math.max(1, Math.ceil(visibles.length / TAM));
        if (pagina > totalPaginas) pagina = totalPaginas;
        const desde = (pagina - 1) * TAM;
        const trozo = visibles.slice(desde, desde + TAM);
        cuerpo.replaceChildren();
        trozo.forEach(u => {
            const propio = !!yo && u.id === yo.id;
            const fila = el('tr');

            const tdUsuario = el('td');
            const celda = el('div', 'd-flex align-items-center gap-2');
            celda.append(el('span', 'user-avatar integrante-avatar', iniciales(u.nombre)),
                el('span', 'fw-medium', u.nombre + (propio ? ' (tú)' : '')));
            tdUsuario.appendChild(celda);

            const tdRol = el('td');
            tdRol.appendChild(insigniaRol(u));
            const tdEstado = el('td');
            tdEstado.appendChild(insigniaEstado(u));

            const tdAcc = el('td');
            const grupo = el('div', 'btn-group');
            grupo.append(
                boton('btn-outline-secondary', 'bi-eye', 'Ver detalle de ' + u.nombre, () => verDetalle(u)),
                boton('btn-outline-primary', 'bi-pencil', 'Editar usuario y rol de ' + u.nombre, () => abrir(u)),
                boton('btn-outline-secondary', u.activo ? 'bi-slash-circle' : 'bi-check-circle',
                    propio ? 'No puedes bloquear tu propia cuenta' : (u.activo ? 'Bloquear acceso' : 'Reactivar acceso'),
                    () => cambiarEstado(u), propio),
                boton('btn-outline-danger', 'bi-trash',
                    propio ? 'No puedes eliminar tu propia cuenta' : 'Eliminar a ' + u.nombre,
                    () => eliminar(u), propio));
            tdAcc.appendChild(grupo);

            fila.append(tdUsuario, el('td', '', u.correo), tdRol, tdEstado, el('td', '', fecha(u.fechaRegistro)), tdAcc);
            cuerpo.appendChild(fila);
        });
        document.getElementById('sinResultados').hidden = visibles.length > 0;
        document.getElementById('textoPagina').textContent = visibles.length
            ? 'Mostrando ' + (desde + 1) + ' - ' + (desde + trozo.length) + ' de ' + visibles.length + ' usuarios'
            : 'Sin resultados';
        pintarPaginacion(totalPaginas);
        document.getElementById('totalUsuarios').textContent = lista.length;
        document.getElementById('totalAdmins').textContent = lista.filter(u => u.rol === 'ADMIN').length;
        document.getElementById('totalActivos').textContent = lista.filter(u => u.activo).length;
        document.getElementById('totalBloqueados').textContent = lista.filter(u => !u.activo).length;
    };

    const cargar = async () => {
        try { lista = await pedir('/api/admin/usuarios/detalle'); llenarProyectos(); pintar(); }
        catch (e) { avisar(e.message, true); }
    };

    const verDetalle = u => {
        document.getElementById('detNombre').textContent = u.nombre;
        document.getElementById('detCorreo').textContent = u.correo;
        document.getElementById('detTelefono').textContent = u.telefono || '—';
        document.getElementById('detEspecialidad').textContent = u.especialidad || 'Sin especialidad';
        document.getElementById('detRol').replaceChildren(insigniaRol(u));
        document.getElementById('detEstado').replaceChildren(insigniaEstado(u));
        document.getElementById('detRegistro').textContent = fecha(u.fechaRegistro);
        const proyectos = document.getElementById('detProyectos');
        proyectos.replaceChildren();
        if (!u.proyectos.length) proyectos.textContent = 'No participa en proyectos.';
        u.proyectos.forEach(p => proyectos.appendChild(el('span', 'badge rounded-pill text-bg-light border me-1', p)));
        modalDetalle.show();
    };

    const abrir = usuario => {
        form.reset();
        errorForm.textContent = '';
        document.getElementById('usuarioId').value = usuario ? usuario.id : '';
        document.getElementById('tituloModal').textContent = usuario ? 'Editar usuario' : 'Nuevo usuario';
        document.getElementById('usuarioNombre').value = usuario ? usuario.nombre : '';
        document.getElementById('usuarioCorreo').value = usuario ? usuario.correo : '';
        document.getElementById('usuarioRol').value = usuario ? usuario.rol : 'USUARIO';
        document.getElementById('usuarioRol').disabled = !!(usuario && yo && usuario.id === yo.id);
        document.getElementById('usuarioClave').required = !usuario;
        document.getElementById('grupoClave').hidden = !!usuario;
        modal.show();
    };

    const cambiarEstado = async usuario => {
        const bloquear = usuario.activo;
        if (bloquear && !window.confirm('¿Bloquear el acceso de ' + usuario.nombre + '?')) return;
        try {
            await pedir('/api/admin/usuarios/' + usuario.id + '/estado', json('PATCH', { activo: !bloquear }));
            avisar(bloquear ? 'Acceso bloqueado.' : 'Acceso reactivado.', false);
            await cargar();
        } catch (e) { avisar(e.message, true); }
    };

    const eliminar = async usuario => {
        if (!window.confirm('¿Eliminar a ' + usuario.nombre + '? Esta acción no se puede deshacer.')) return;
        try {
            await pedir('/api/miembro3/usuarios/' + usuario.id, { method: 'DELETE' });
            avisar('Usuario eliminado.', false);
            await cargar();
        } catch (e) { avisar(e.message, true); }
    };

    form.addEventListener('submit', async evento => {
        evento.preventDefault();
        errorForm.textContent = '';
        const id = document.getElementById('usuarioId').value;
        const datos = {
            nombre: document.getElementById('usuarioNombre').value.trim(),
            correo: document.getElementById('usuarioCorreo').value.trim(),
            rol: document.getElementById('usuarioRol').value
        };
        try {
            if (id) {
                await pedir('/api/admin/usuarios/' + id, json('PUT', datos));
            } else {
                datos.contrasena = document.getElementById('usuarioClave').value;
                await pedir('/api/admin/usuarios', json('POST', datos));
            }
            modal.hide();
            avisar(id ? 'Usuario actualizado.' : 'Usuario creado.', false);
            await cargar();
        } catch (e) { errorForm.textContent = e.message; }
    });

    Object.values(f).forEach(campo => campo.addEventListener('input', () => { pagina = 1; pintar(); }));
    document.getElementById('btnLimpiar').addEventListener('click', () => {
        Object.values(f).forEach(campo => { campo.value = ''; });
        pagina = 1;
        pintar();
    });
    document.getElementById('btnNuevoUsuario').addEventListener('click', () => abrir(null));

    window.AdminUtil.cuenta.then(async c => { yo = c; await cargar(); }).catch(e => avisar(e.message, true));
})();