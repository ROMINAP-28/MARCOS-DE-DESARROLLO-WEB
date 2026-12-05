(() => {
    const { pedir, avisar } = window.AdminUtil;
    pedir('/api/admin/usuarios/detalle').then(lista => {
        document.getElementById('cuentaAdmin').textContent = lista.filter(u => u.rol === 'ADMIN').length;
        document.getElementById('cuentaUsuario').textContent = lista.filter(u => u.rol !== 'ADMIN').length;
    }).catch(e => avisar(e.message, true));
})();