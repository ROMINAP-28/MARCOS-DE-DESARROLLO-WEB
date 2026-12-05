// Configuración con distribución tipo «Ajustes»: lista de secciones a la izquierda y contenido a la derecha.
// No toca la lógica de configuracion.js (perfil, tema y vista compacta); solo muestra y oculta secciones.
(() => {
    const items = [...document.querySelectorAll('.settings-item[data-seccion]')];
    const secciones = [...document.querySelectorAll('.settings-section[data-seccion]')];
    if (!items.length) return;

    const mostrar = nombre => {
        secciones.forEach(s => { s.hidden = s.dataset.seccion !== nombre; });
        items.forEach(i => {
            const activo = i.dataset.seccion === nombre;
            i.classList.toggle('active', activo);
            i.setAttribute('aria-current', activo ? 'true' : 'false');
        });
    };
    const publicas = items.filter(i => !i.hasAttribute('data-solo-admin')).map(i => i.dataset.seccion);
    const hash = (window.location.hash || '').slice(1);

    items.forEach(i => i.addEventListener('click', () => {
        mostrar(i.dataset.seccion);
        window.history.replaceState(null, '', '#' + i.dataset.seccion);
    }));
    mostrar(publicas.includes(hash) ? hash : 'cuenta');

    // Elementos solo para el Administrador (el servidor también protege cada API de administración).
    const poner = (id, texto) => { const e = document.getElementById(id); if (e) e.textContent = texto; };
    fetch('/api/auth/perfil').then(r => (r.ok ? r.json() : null)).then(async perfil => {
        if (!perfil || !perfil.esAdmin) return;
        document.querySelectorAll('[data-solo-admin]').forEach(e => { e.hidden = false; });
        if (hash === 'sistema') mostrar('sistema');
        try {
            const r = await fetch('/api/admin/seguridad');
            if (!r.ok) throw new Error();
            const s = await r.json();
            poner('segRoles', s.roles.join(', '));
            poner('segClaves', s.codificacionClaves);
            poner('segAlgoritmo', s.algoritmoToken);
            poner('segExpiracion', s.expiracionTokenMinutos + ' minutos');
            poner('segSesion', s.expiracionSesion);
            poner('segSecreto', s.secretoDefinido ? 'Definida en la configuración' : 'No definida: se genera una al arrancar');
            poner('segAdmin', s.correoAdminInicial);
        } catch (error) {
            poner('segRoles', 'No se pudieron cargar los parámetros.');
        }
    }).catch(() => { /* sin sesión: las secciones de administración siguen ocultas */ });
})();