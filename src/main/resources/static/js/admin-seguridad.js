(() => {
    const { pedir, avisar } = window.AdminUtil;
    pedir('/api/admin/seguridad').then(s => {
        document.getElementById('segAlgoritmo').textContent = s.algoritmoToken;
        document.getElementById('segExpiracion').textContent = s.expiracionTokenMinutos + ' minutos';
        document.getElementById('segSesion').textContent = s.expiracionSesion;
        document.getElementById('segClaves').textContent = s.codificacionClaves;
        document.getElementById('segSecreto').textContent = s.secretoDefinido
            ? 'Definido en la configuración' : 'No definido: se genera uno aleatorio al arrancar';
        document.getElementById('segAdmin').textContent = s.correoAdminInicial;
        document.getElementById('segRoles').textContent = s.roles.join(', ');
    }).catch(e => avisar(e.message, true));
})();