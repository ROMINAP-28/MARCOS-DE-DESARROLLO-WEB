const { createApp } = Vue;

const TIPOS = {
    NUEVA_ASIGNACION: ['Nueva asignación', 'bi-person-check'],
    TAREA_POR_VENCER: ['Tarea próxima a vencer', 'bi-alarm'],
    TAREA_VENCIDA: ['Tarea vencida', 'bi-exclamation-triangle'],
    CAMBIO_ESTADO: ['Cambio de estado', 'bi-arrow-repeat'],
    NUEVO_PROYECTO: ['Nuevo proyecto', 'bi-folder-plus'],
    PROYECTO_MODIFICADO: ['Modificación de proyecto', 'bi-pencil-square'],
    RECURSO_ASIGNADO: ['Recursos asignados', 'bi-box-seam']
};

createApp({
    data() {
        return { usuario: 'Usuario', tipo: '', soloNoLeidas: false, lista: [], cargando: true, error: '',
                tipos: TIPOS };
    },
    mounted() {
        this.cargarUsuario();
        this.cargar();
        // Se actualiza sola cuando llega un aviso nuevo por WebSocket.
        this.alAviso = () => this.cargar();
        window.addEventListener('gestion:notificacion', this.alAviso);
    },
    beforeUnmount() { window.removeEventListener('gestion:notificacion', this.alAviso); },
    methods: {
        async pedir(url, opciones) {
            const r = await fetch(url, opciones);
            if (!r.ok) throw new Error('No se pudo completar la operación.');
            return r.status === 204 ? null : r.json();
        },
        async cargarUsuario() {
            try { const c = await this.pedir('/api/auth/yo'); if (c && c.nombre) this.usuario = c.nombre; } catch (e) { /* por defecto */ }
        },
        async cargar() {
            const p = new URLSearchParams();
            if (this.tipo) p.set('tipo', this.tipo);
            if (this.soloNoLeidas) p.set('soloNoLeidas', 'true');
            try { this.lista = await this.pedir('/api/miembro3/notificaciones' + (p.toString() ? '?' + p : '')); this.error = ''; }
            catch (e) { this.error = e.message; }
            this.cargando = false;
        },
        async marcar(n) { await this.hacer(`/api/miembro3/notificaciones/${n.id}/leida`, 'PATCH'); },
        async eliminar(n) { await this.hacer(`/api/miembro3/notificaciones/${n.id}`, 'DELETE'); },
        async marcarTodas() { await this.hacer('/api/miembro3/notificaciones/leidas', 'PATCH'); },
        async eliminarLeidas() { await this.hacer('/api/miembro3/notificaciones/leidas', 'DELETE'); },
        async hacer(url, method) {
            try { await this.pedir(url, { method }); await this.cargar(); window.dispatchEvent(new CustomEvent('gestion:contador-actualizar')); }
            catch (e) { this.error = e.message; }
        },
        icono(tipo) { return ((this.tipos[tipo] || [])[1]) || 'bi-bell'; },
        formatear(v) { const f = new Date(v); return Number.isNaN(f.getTime()) ? '' : f.toLocaleString('es-PE', { dateStyle: 'medium', timeStyle: 'short' }); },
        iniciales(nombre) {
            const p = String(nombre || '').trim().split(/\s+/).filter(Boolean);
            return p.length ? (p[0][0] + (p[1] ? p[1][0] : '')).toUpperCase() : 'U';
        }
    }
}).mount('#notifApp');