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
    // Atajo: tecla "/" enfoca el buscador del catalogo.
    const buscador = document.querySelector('.contenido input[name="q"]') || document.getElementById('buscar-global');
    document.addEventListener('keydown', e => {
        if (e.key === '/' && buscador && document.activeElement.tagName !== 'INPUT') { e.preventDefault(); buscador.focus(); }
    });
});
