const { test } = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const vm = require('node:vm');

const plantilla = readFileSync(join(__dirname,
    '../../main/resources/templates/auth/registro.html'), 'utf8');
const estilo = readFileSync(join(__dirname,
    '../../main/resources/static/css/style.css'), 'utf8');
const codigo = plantilla.match(/<script>\s*([\s\S]*?)<\/script>/)?.[1];

function crearFormulario(fetch) {
    let componente;
    vm.runInNewContext(codigo, { Vue: { createApp(opciones) {
        componente = opciones;
        return { mount() {} };
    } }, fetch, console });
    return { ...componente.data(), ...componente.methods };
}

test('el checkbox es visible al marcarlo y el teléfono no es obligatorio', async () => {
    assert.match(estilo, /#registroApp \.form-check-input:checked\s*\{[^}]*background-color:\s*#2563eb;/);
    assert.match(plantilla, /id="aceptarTerminos"\s+v-model="aceptaTerminos"\s+required/);
    assert.match(plantilla, /type="tel"\s+id="telefonoRegistro"[\s\S]*?maxlength="20"/);
    const solicitudes = [];
    const estado = crearFormulario(async (url, opciones) => {
        solicitudes.push({ url, datos: JSON.parse(opciones.body) });
        return { ok: true, json: async () => ({ mensaje: 'Cuenta creada' }) };
    });
    estado.nombre = 'Ana';
    estado.correo = 'ana@ejemplo.test';
    estado.contrasena = 'secreto-1234';
    estado.confirmarContrasena = 'secreto-1234';
    await estado.registrar();
    assert.match(estado.mensaje, /Debes aceptar/);
    assert.equal(solicitudes.length, 0);

    estado.aceptaTerminos = true;
    estado.telefono = '999123456';
    await estado.registrar();
    assert.equal(solicitudes[0].url, '/api/auth/registro');
    assert.equal(solicitudes[0].datos.telefono, '999123456');
    assert.equal(estado.telefono, '');
    assert.equal(estado.aceptaTerminos, false);

    estado.nombre = 'Ana';
    estado.correo = 'ana2@ejemplo.test';
    estado.contrasena = 'secreto-1234';
    estado.confirmarContrasena = 'secreto-1234';
    estado.aceptaTerminos = true;
    await estado.registrar();
    assert.equal(solicitudes[1].datos.telefono, null);
});
