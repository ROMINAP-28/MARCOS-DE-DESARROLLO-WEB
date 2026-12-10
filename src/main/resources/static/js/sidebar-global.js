// Menú lateral común a todas las pantallas: PRINCIPAL arriba y SOPORTE (Configuración + Ayuda) abajo.
// Si la persona es Administradora, entre ambos aparece ADMINISTRACIÓN (Usuarios, Roles y permisos, Especialidades).
// Reconstruye solo la parte del menú; conserva el perfil (nombre/iniciales con Vue) y el botón
// «Cerrar sesión» original (que ya trae su token CSRF). Si la página ya tiene el menú nuevo, solo agrega ADMINISTRACIÓN.
(() => {
    const ITEMS_PRINCIPAL = [
        ['/dashboard', 'bi-grid-1x2', 'Dashboard'],
        ['/proyectos', 'bi-folder', 'Proyectos'],
        ['/tareas', 'bi-check2-square', 'Tareas'],
        ['/equipo', 'bi-people', 'Equipo'],
        ['/reportes', 'bi-bar-chart', 'Reportes'],
        ['/notificaciones', 'bi-bell', 'Notificaciones']
    ];
    const ITEMS_ADMIN = [
        ['/admin/usuarios', 'bi-person', 'Usuarios'],
        ['/admin/roles', 'bi-shield-check', 'Roles y permisos'],
        ['/admin/especialidades', 'bi-award', 'Especialidades']
    ];
    const ITEMS_SOPORTE = [
        ['/configuracion', 'bi-gear', 'Configuración'],
        ['/ayuda', 'bi-question-circle', 'Ayuda']
    ];

    const el = (tag, clase, texto) => {
        const e = document.createElement(tag);
        if (clase) e.className = clase;
        if (texto !== undefined) e.textContent = texto;
        return e;
    };

    const crearNav = (items, etiqueta) => {
        const nav = el('nav', 'nav flex-column dashboard-nav');
        nav.setAttribute('aria-label', etiqueta);
        const actual = window.location.pathname.replace(/\/+$/, '') || '/';
        items.forEach(([ruta, icono, texto]) => {
            const a = el('a', 'nav-link' + (actual === ruta ? ' active' : ''));
            a.href = ruta;
            if (actual === ruta) a.setAttribute('aria-current', 'page');
            const i = el('i', 'bi ' + icono);
            i.setAttribute('aria-hidden', 'true');
            a.append(i, el('span', '', texto));
            if (ruta === '/notificaciones') {
                const b = el('span', 'nav-badge', '0');
                b.setAttribute('data-contador-notificaciones', '');
                b.hidden = true;
                a.appendChild(b);
            }
            nav.appendChild(a);
        });
        return nav;
    };

    // Solo el Administrador ve esta sección (el servidor igual protege cada ruta y cada API).
    const agregarAdministracion = (aside, antesDe) => {
        fetch('/api/auth/perfil').then(r => (r.ok ? r.json() : null)).then(perfil => {
            if (!perfil || !perfil.esAdmin) return;
            // El Administrador tiene un único dashboard: /admin/dashboard.
            const inicio = aside.querySelector('a.nav-link[href="/dashboard"]');
            if (inicio) {
                inicio.setAttribute('href', '/admin/dashboard');
                if (window.location.pathname.replace(/\/+$/, '') === '/admin/dashboard') {
                    inicio.classList.add('active');
                    inicio.setAttribute('aria-current', 'page');
                }
            }
            
            // El Administrador gestiona las tareas en su propia pantalla: /admin/tareas.
            const tareasEnlace = aside.querySelector('a.nav-link[href="/tareas"]');
            if (tareasEnlace) {
                tareasEnlace.setAttribute('href', '/admin/tareas');
                if (window.location.pathname.replace(/\/+$/, '') === '/admin/tareas') {
                    tareasEnlace.classList.add('active');
                    tareasEnlace.setAttribute('aria-current', 'page');
                }
            }
            if (aside.querySelector('.sidebar-admin')) return;
            const bloque = el('div', 'sidebar-admin');
            bloque.append(el('div', 'sidebar-seccion', 'ADMINISTRACIÓN'), crearNav(ITEMS_ADMIN, 'Administración'));
            antesDe.parentNode.insertBefore(bloque, antesDe);
        }).catch(() => { /* sin sesión: no se muestra */ });
    };

    const iniciar = () => {
        const aside = document.querySelector('aside.dashboard-sidebar');
        if (!aside) return;
        const yaTieneMenu = aside.querySelector('.sidebar-soporte');
        if (yaTieneMenu) { agregarAdministracion(aside, yaTieneMenu); return; }
        const perfil = aside.querySelector('.sidebar-profile');
        if (!perfil) return;

        // Rol visible bajo el nombre (lo completa notificaciones.js desde /api/auth/perfil).
        const rol = perfil.querySelector('small');
        if (rol) rol.setAttribute('data-rol-usuario', '');

        // Conserva el formulario de cierre de sesión original (lleva el token CSRF).
        let salir = aside.querySelector('form[action$="/logout"]');
        if (salir) salir.remove();
        else {
            salir = el('form', 'px-3 mt-3');
            salir.method = 'post';
            salir.action = '/logout';
            const boton = el('button', 'btn btn-outline-secondary w-100', 'Cerrar sesión');
            boton.type = 'submit';
            const token = document.querySelector('meta[name="_csrf"]')?.content;
            if (token) {
                const campo = el('input');
                campo.type = 'hidden'; campo.name = '_csrf'; campo.value = token;
                salir.appendChild(campo);
            }
            salir.appendChild(boton);
        }

        // Quita el menú anterior (todo lo que sigue al perfil).
        while (perfil.nextSibling) perfil.nextSibling.remove();

        aside.appendChild(el('hr'));
        aside.appendChild(el('div', 'sidebar-seccion', 'PRINCIPAL'));
        aside.appendChild(crearNav(ITEMS_PRINCIPAL, 'Navegación principal'));
        const abajo = el('div', 'sidebar-soporte');
        abajo.append(el('div', 'sidebar-seccion', 'SOPORTE'), crearNav(ITEMS_SOPORTE, 'Soporte'), salir);
        aside.appendChild(abajo);
        agregarAdministracion(aside, abajo);
    };

    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', iniciar);
    else iniciar();
})();
