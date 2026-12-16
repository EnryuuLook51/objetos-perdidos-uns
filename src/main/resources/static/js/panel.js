// Graficos del panel: linea semanal con cursor y tooltip, y tooltips de las demas marcas.
{
    const NS = 'http://www.w3.org/2000/svg';
    const SERIES = [
        { clave: 'hallados', nombre: 'Hallados', color: '#257de0' },
        { clave: 'devueltos', nombre: 'Devueltos', color: '#f47230' }
    ];

    const el = (tag, attrs, padre) => {
        const n = document.createElementNS(NS, tag);
        for (const k in attrs) n.setAttribute(k, attrs[k]);
        if (padre) padre.appendChild(n);
        return n;
    };

    // Tooltip generico para barras, segmentos, celdas y medidores (data-tip).
    const tip = document.createElement('div');
    tip.className = 'tooltip tooltip-flotante';
    tip.hidden = true;
    document.body.appendChild(tip);
    const mostrar = (objetivo, x, y) => {
        const texto = objetivo.dataset.tip;
        const [valor, ...resto] = texto.split(' · ');
        tip.replaceChildren();
        const b = document.createElement('b'); b.textContent = valor;
        const s = document.createElement('span'); s.textContent = resto.join(' · ');
        tip.append(b, s);
        tip.hidden = false;
        const r = tip.getBoundingClientRect();
        tip.style.left = Math.min(window.innerWidth - r.width - 8, Math.max(8, x - r.width / 2)) + 'px';
        tip.style.top = Math.max(8, y - r.height - 12) + 'px';
    };
    // Se oculta al salir, al desplazarse, al tocar fuera o con Escape (nunca queda "pegado").
    const ocultar = () => { tip.hidden = true; };
    window.addEventListener('scroll', ocultar, { passive: true });
    window.addEventListener('blur', ocultar);
    document.addEventListener('keydown', e => { if (e.key === 'Escape') ocultar(); });
    document.addEventListener('pointerdown', e => { if (!e.target.closest('[data-tip]')) ocultar(); });
    document.querySelectorAll('[data-tip]').forEach(n => {
        n.addEventListener('pointermove', e => mostrar(n, e.clientX, e.clientY));
        n.addEventListener('pointerleave', ocultar);
        n.addEventListener('pointercancel', ocultar);
        n.addEventListener('focus', () => { const r = n.getBoundingClientRect(); mostrar(n, r.left + r.width / 2, r.top); });
        n.addEventListener('blur', () => { tip.hidden = true; });
    });

    // Grafico de lineas.
    const caja = document.getElementById('grafico-semanas');
    const fuente = document.getElementById('datos-semanas');
    if (caja && fuente) {
        const datos = JSON.parse(fuente.textContent || '[]');
        const svg = caja.querySelector('svg');
        const tt = caja.querySelector('.tooltip');
        let indice = datos.length - 1;
        let geo = null;

        const dibujar = () => {
            const ancho = caja.clientWidth, alto = Math.max(250, caja.clientHeight);
            const m = { a: 14, d: 92, b: 30, i: 30 };
            svg.setAttribute('viewBox', `0 0 ${ancho} ${alto}`);
            svg.setAttribute('width', ancho); svg.setAttribute('height', alto);
            svg.replaceChildren();
            if (!datos.length) return;
            const maxDato = Math.max(...datos.flatMap(d => [d.hallados, d.devueltos]));
            const paso = maxDato <= 5 ? 1 : maxDato <= 10 ? 2 : 5;
            const tope = Math.max(paso * 4, Math.ceil(maxDato / paso) * paso);
            const x = i => m.i + (datos.length === 1 ? 0 : i * (ancho - m.i - m.d) / (datos.length - 1));
            const y = v => m.a + (alto - m.a - m.b) * (1 - v / tope);

            for (let v = 0; v <= tope; v += paso) {
                el('line', { x1: m.i, x2: ancho - m.d + 8, y1: y(v), y2: y(v), class: 'rejilla-linea' }, svg);
                el('text', { x: m.i - 8, y: y(v) + 4, class: 'eje', 'text-anchor': 'end' }, svg).textContent = v;
            }
            const separacion = datos.length > 1 ? (ancho - m.i - m.d) / (datos.length - 1) : ancho;
            const cada = Math.max(1, Math.ceil(56 / separacion));
            datos.forEach((d, i) => {
                if ((datos.length - 1 - i) % cada !== 0) return;
                el('text', { x: x(i), y: alto - 8, class: 'eje', 'text-anchor': 'middle' }, svg).textContent = d.semana;
            });

            const area = `M${x(0)},${y(0)} ` + datos.map((d, i) => `L${x(i)},${y(d.hallados)}`).join(' ') + ` L${x(datos.length - 1)},${y(0)} Z`;
            el('path', { d: area, fill: SERIES[0].color, 'fill-opacity': .1 }, svg);
            const cursor = el('line', { y1: m.a, y2: alto - m.b, class: 'cursor' }, svg);

            const finales = [];
            SERIES.forEach(s => {
                el('path', { d: datos.map((d, i) => `${i ? 'L' : 'M'}${x(i)},${y(d[s.clave])}`).join(' '), fill: 'none', stroke: s.color, 'stroke-width': 2, 'stroke-linejoin': 'round', 'stroke-linecap': 'round' }, svg);
                const u = datos.length - 1;
                el('circle', { cx: x(u), cy: y(datos[u][s.clave]), r: 4.5, fill: s.color, stroke: '#fff', 'stroke-width': 2 }, svg);
                finales.push({ s, y: y(datos[u][s.clave]), v: datos[u][s.clave] });
            });
            // Etiquetas al final de cada linea, separadas si se cruzan.
            finales.sort((a, b) => a.y - b.y);
            if (finales.length === 2 && finales[1].y - finales[0].y < 18) {
                const medio = (finales[0].y + finales[1].y) / 2;
                finales[0].y = medio - 9; finales[1].y = medio + 9;
            }
            finales.forEach(f => {
                const t = el('text', { x: ancho - m.d + 16, y: f.y + 4, class: 'etiqueta-final' }, svg);
                const v = el('tspan', { class: 'valor' }, t); v.textContent = f.v + ' ';
                const n = el('tspan', {}, t); n.textContent = f.s.nombre.toLowerCase();
            });
            const puntos = SERIES.map(s => el('circle', { r: 5, fill: s.color, stroke: '#fff', 'stroke-width': 2, visibility: 'hidden' }, svg));
            geo = { x, y, cursor, puntos, ancho, m };
            marcar(null);
        };

        const marcar = i => {
            if (!geo) return;
            if (i === null) {
                geo.cursor.setAttribute('visibility', 'hidden');
                geo.puntos.forEach(p => p.setAttribute('visibility', 'hidden'));
                tt.hidden = true;
                return;
            }
            const d = datos[i], cx = geo.x(i);
            geo.cursor.setAttribute('x1', cx); geo.cursor.setAttribute('x2', cx);
            geo.cursor.setAttribute('visibility', 'visible');
            SERIES.forEach((s, k) => {
                geo.puntos[k].setAttribute('cx', cx); geo.puntos[k].setAttribute('cy', geo.y(d[s.clave]));
                geo.puntos[k].setAttribute('visibility', 'visible');
            });
            tt.replaceChildren();
            const cab = document.createElement('small'); cab.textContent = 'Semana del ' + d.semana;
            tt.appendChild(cab);
            SERIES.forEach(s => {
                const fila = document.createElement('div');
                const clave = document.createElement('i'); clave.style.background = s.color;
                const b = document.createElement('b'); b.textContent = d[s.clave];
                const n = document.createElement('span'); n.textContent = s.nombre;
                fila.append(clave, b, n); tt.appendChild(fila);
            });
            tt.hidden = false;
            const izquierda = cx + 14 + tt.offsetWidth > geo.ancho ? cx - tt.offsetWidth - 14 : cx + 14;
            tt.style.left = izquierda + 'px';
        };

        caja.addEventListener('pointermove', e => {
            if (!geo) return;
            const r = caja.getBoundingClientRect();
            const px = e.clientX - r.left;
            let mejor = 0, dist = Infinity;
            datos.forEach((_, i) => { const dd = Math.abs(geo.x(i) - px); if (dd < dist) { dist = dd; mejor = i; } });
            indice = mejor; marcar(mejor);
        });
        caja.addEventListener('pointerleave', () => marcar(null));
        caja.addEventListener('pointercancel', () => marcar(null));
        window.addEventListener('scroll', () => { if (document.activeElement !== caja) marcar(null); }, { passive: true });
        caja.addEventListener('focus', () => marcar(indice));
        caja.addEventListener('blur', () => marcar(null));
        caja.addEventListener('keydown', e => {
            if (e.key === 'ArrowLeft') { indice = Math.max(0, indice - 1); marcar(indice); e.preventDefault(); }
            if (e.key === 'ArrowRight') { indice = Math.min(datos.length - 1, indice + 1); marcar(indice); e.preventDefault(); }
        });
        const observador = new ResizeObserver(dibujar);
        observador.observe(caja);
    }
}
