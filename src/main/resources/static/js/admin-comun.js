// Utilidades compartidas por las pantallas de administración.
window.AdminUtil = (() => {
    const pedir = async (url, opciones) => {
        const r = await fetch(url, opciones);
        if (!r.ok) throw new Error((await r.json().catch(() => ({}))).mensaje || 'Error ' + r.status);
        return r.status === 204 ? null : r.json();
    };
    const json = (metodo, datos) => ({
        method: metodo, headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(datos)
    });
    const iniciales = n => (n || '?').split(/\s+/).filter(Boolean).slice(0, 2)
        .map(p => p[0].toUpperCase()).join('');
    const fecha = v => {
        const f = v ? new Date(v) : null;
        return f && !Number.isNaN(f.getTime())
            ? f.toLocaleDateString('es-PE', { day: '2-digit', month: 'short', year: 'numeric' }) : '—';
    };
    // Mensajes con las mismas alertas de Bootstrap que usa el resto del sistema.
    const avisar = (texto, error) => {
        const caja = document.getElementById('mensajeAdmin');
        if (!caja) return;
        caja.textContent = texto;
        caja.className = 'alert ' + (error ? 'alert-danger' : 'alert-success');
        caja.hidden = false;
    };
    const cuenta = pedir('/api/auth/yo');
    cuenta.then(c => {
        const n = document.getElementById('perfilNombre');
        const a = document.getElementById('perfilAvatar');
        if (n) n.textContent = c.nombre;
        if (a) a.textContent = iniciales(c.nombre);
    }).catch(() => { /* sin sesión: csrf.js redirige al login */ });
    return { pedir, json, iniciales, fecha, avisar, cuenta };
})();