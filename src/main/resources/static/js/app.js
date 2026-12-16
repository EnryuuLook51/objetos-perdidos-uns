// Pequenas mejoras de interfaz sin dependencias externas.
document.addEventListener('DOMContentLoaded', () => {
    // Los avisos se pueden cerrar y los de exito desaparecen solos.
    document.querySelectorAll('.aviso.descartable').forEach(aviso => {
        const cerrar = () => { aviso.classList.add('saliendo'); setTimeout(() => aviso.remove(), 250); };
        aviso.querySelector('.aviso-cerrar')?.addEventListener('click', cerrar);
        if (aviso.classList.contains('ok')) setTimeout(cerrar, 6000);
    });
    // Los selectores marcados se envian solos al cambiar (por ejemplo, el orden del catalogo).
    document.querySelectorAll('select.auto-enviar').forEach(sel =>
        sel.addEventListener('change', () => sel.form.submit()));
    // Evita doble envio de formularios (por ejemplo, confirmar una devolucion dos veces).
    document.querySelectorAll('form[method="post"]').forEach(form =>
        form.addEventListener('submit', () => {
            const boton = form.querySelector('button[type="submit"]');
            if (boton) setTimeout(() => { boton.disabled = true; boton.classList.add('cargando'); }, 0);
        }));
    // Campos de archivo que se envian solos al elegir (cambiar foto desde la ficha).
    document.querySelectorAll('input[type="file"][data-auto-enviar]').forEach(inp =>
        inp.addEventListener('change', () => { if (inp.files.length) inp.form.submit(); }));
    // Vista previa de la foto antes de registrar el objeto.
    document.querySelectorAll('input[type="file"][data-vista-previa]').forEach(inp => {
        const zona = document.querySelector(`label[for="${inp.id}"]`);
        const img = zona?.querySelector('.foto-vista');
        inp.addEventListener('change', () => {
            const archivo = inp.files[0];
            if (!img) return;
            if (!archivo) { img.hidden = true; zona.classList.remove('con-foto'); return; }
            if (img.src) URL.revokeObjectURL(img.src);
            img.src = URL.createObjectURL(archivo);
            img.hidden = false;
            zona.classList.add('con-foto');
        });
    });
    // Contador de caracteres en los textos largos.
    document.querySelectorAll('textarea[data-contador]').forEach(t => {
        const salida = t.closest('label')?.querySelector('.contador-texto');
        const min = Number(t.getAttribute('minlength') || 0), max = Number(t.getAttribute('maxlength') || 0);
        const pintar = () => {
            if (!salida) return;
            const n = t.value.trim().length;
            salida.textContent = n < min ? `Faltan ${min - n} caracteres` : `${n}/${max}`;
            salida.classList.toggle('falta', n < min);
        };
        t.addEventListener('input', pintar); pintar();
    });
    // Atajo: tecla "/" enfoca el buscador del catalogo.
    const buscador = document.querySelector('.contenido input[name="q"]') || document.getElementById('buscar-global');
    document.addEventListener('keydown', e => {
        if (e.key === '/' && buscador && document.activeElement.tagName !== 'INPUT') { e.preventDefault(); buscador.focus(); }
    });
});

// App instalable (PWA): registra el service worker y ofrece "Instalar la app" cuando el navegador lo permite.
if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => navigator.serviceWorker.register('/sw.js').catch(() => {}));
}
let pedidoInstalar = null;
window.addEventListener('beforeinstallprompt', e => {
    e.preventDefault();
    pedidoInstalar = e;
    document.querySelectorAll('[data-instalar]').forEach(b => { b.hidden = false; });
});
window.addEventListener('appinstalled', () => {
    pedidoInstalar = null;
    document.querySelectorAll('[data-instalar]').forEach(b => { b.hidden = true; });
});
document.addEventListener('click', async e => {
    const boton = e.target.closest('[data-instalar]');
    if (!boton || !pedidoInstalar) return;
    pedidoInstalar.prompt();
    await pedidoInstalar.userChoice;
    pedidoInstalar = null;
    boton.hidden = true;
});
