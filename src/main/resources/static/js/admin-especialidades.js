// Especialidades: usa la API existente /api/miembro3/especialidades (editar y eliminar exigen ADMIN).
(() => {
    const { pedir, json, avisar } = window.AdminUtil;
    const cuerpo = document.getElementById('tablaEspecialidades');
    if (!cuerpo) return;
    const modal = new bootstrap.Modal(document.getElementById('modalEspecialidad'));
    const form = document.getElementById('formEspecialidad');
    const errorForm = document.getElementById('errorEspecialidad');

    const el = (etiqueta, clase, texto) => {
        const e = document.createElement(etiqueta);
        if (clase) e.className = clase;
        if (texto !== undefined) e.textContent = texto;
        return e;
    };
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

    const abrir = e => {
        form.reset();
        errorForm.textContent = '';
        document.getElementById('espId').value = e ? e.id : '';
        document.getElementById('tituloEsp').textContent = e ? 'Editar especialidad' : 'Nueva especialidad';
        document.getElementById('espNombre').value = e ? e.nombre : '';
        document.getElementById('espDescripcion').value = e && e.descripcion ? e.descripcion : '';
        modal.show();
    };

    const cargar = async () => {
        try {
            const [lista, usuarios] = await Promise.all([
                pedir('/api/miembro3/especialidades'),
                pedir('/api/admin/usuarios/detalle')
            ]);
            const conteo = {};
            usuarios.forEach(u => { if (u.especialidad) conteo[u.especialidad] = (conteo[u.especialidad] || 0) + 1; });
            cuerpo.replaceChildren();
            lista.forEach(e => {
                const fila = el('tr');
                const grupo = el('div', 'btn-group');
                grupo.append(
                    boton('btn-outline-primary', 'bi-pencil', 'Editar ' + e.nombre, () => abrir(e)),
                    boton('btn-outline-danger', 'bi-trash', 'Eliminar ' + e.nombre, async () => {
                        if (!window.confirm('¿Eliminar la especialidad ' + e.nombre + '?')) return;
                        try {
                            await pedir('/api/miembro3/especialidades/' + e.id, { method: 'DELETE' });
                            avisar('Especialidad eliminada.', false);
                            await cargar();
                        } catch (err) { avisar(err.message, true); }
                    }));
                const tdAcc = el('td');
                tdAcc.appendChild(grupo);
                const tdUsuarios = el('td');
                tdUsuarios.appendChild(el('span', 'badge rounded-pill text-bg-light border', String(conteo[e.nombre] || 0)));
                fila.append(el('td', 'fw-medium', e.nombre), el('td', '', e.descripcion || '—'), tdUsuarios, tdAcc);
                cuerpo.appendChild(fila);
            });
            document.getElementById('conteoEsp').textContent = lista.length
                ? 'Mostrando 1 - ' + lista.length + ' de ' + lista.length + ' especialidades'
                : 'No hay especialidades registradas';
        } catch (e) { avisar(e.message, true); }
    };

    form.addEventListener('submit', async evento => {
        evento.preventDefault();
        errorForm.textContent = '';
        const id = document.getElementById('espId').value;
        const datos = {
            nombre: document.getElementById('espNombre').value.trim(),
            descripcion: document.getElementById('espDescripcion').value.trim()
        };
        try {
            await pedir('/api/miembro3/especialidades' + (id ? '/' + id : ''), json(id ? 'PUT' : 'POST', datos));
            modal.hide();
            avisar(id ? 'Especialidad actualizada.' : 'Especialidad creada.', false);
            await cargar();
        } catch (e) { errorForm.textContent = e.message; }
    });

    document.getElementById('btnNuevaEsp').addEventListener('click', () => abrir(null));
    cargar();
})();