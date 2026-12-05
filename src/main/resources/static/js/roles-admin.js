(() => {
    const tarjeta = document.getElementById('tarjetaRoles');
    if (!tarjeta) return;
    fetch('/api/auth/perfil').then(r => (r.ok ? r.json() : null)).then(perfil => {
        if (perfil && perfil.esAdmin) tarjeta.hidden = false;
    }).catch(() => { /* sin sesión: la tarjeta sigue oculta */ });
})();