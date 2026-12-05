const { test } = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');

const vista = nombre => readFileSync(join(__dirname,
    '../../main/resources/templates/dashboard', nombre), 'utf8');

test('los formularios y el detalle no se cierran al pulsar fuera del modal', () => {
    const proyectos = vista('proyectos.html');
    const tareas = vista('tareas.html');
    const equipo = vista('equipo.html');

    assert.match(proyectos, /v-if="mostrarModal"\s+class="project-modal-backdrop">/);
    assert.match(proyectos, /v-if="mostrarDetalle && detalleSeleccionado"\s+class="project-modal-backdrop">/);
    assert.match(tareas, /v-if="mostrarModal" class="task-modal-backdrop">/);
    assert.doesNotMatch(proyectos + tareas + equipo, /@click\.self="cerrar(?:Modal|Detalle)"/);
    assert.match(proyectos, /class="btn-close"[\s\S]*?@click="cerrarModal"/);
    assert.match(tareas, /class="btn-close"[^>]*@click="cerrarModal"/);
    assert.match(equipo, /class="btn-close"[\s\S]*?@click="cerrarModal"/);
});
