const { createApp } = Vue;

createApp({
    data() { return { usuario: 'Usuario' }; },
    mounted() { this.cargarUsuario(); },
    methods: {
        async cargarUsuario() {
            try {
                const r = await fetch('/api/auth/yo');
                if (r.ok) { const c = await r.json(); if (c && c.nombre) this.usuario = c.nombre; }
            } catch (e) { /* por defecto */ }
        },
        iniciales(nombre) {
            const p = String(nombre || '').trim().split(/\s+/).filter(Boolean);
            return p.length ? (p[0][0] + (p[1] ? p[1][0] : '')).toUpperCase() : 'U';
        }
    }
}).mount('#ayudaApp');