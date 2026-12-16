// Service worker de Objetos perdidos UNS.
// - Archivos estaticos (CSS, JS, imagenes, iconos): se sirven desde la cache y se actualizan en segundo plano.
// - Paginas: siempre desde la red (los datos cambian y dependen de la sesion); sin conexion se muestra /offline.html.
// - Nunca se guardan en cache paginas con datos de usuarios ni las fotos de los objetos.
const VERSION = 'opuns-v1';
const ESTATICOS = [
  '/offline.html', '/css/estilos.css', '/js/app.js', '/js/panel.js', '/manifest.json',
  '/icons/icono-192.png', '/icons/icono-512.png', '/img/login-hero.png', '/img/vacio-busqueda.png'
];

self.addEventListener('install', e => {
  e.waitUntil(caches.open(VERSION).then(c => c.addAll(ESTATICOS)).then(() => self.skipWaiting()));
});

self.addEventListener('activate', e => {
  e.waitUntil(caches.keys()
    .then(claves => Promise.all(claves.filter(k => k !== VERSION).map(k => caches.delete(k))))
    .then(() => self.clients.claim()));
});

const esEstatico = url => /^\/(css|js|img|icons)\//.test(url.pathname) || url.pathname === '/manifest.json';

self.addEventListener('fetch', e => {
  const req = e.request;
  if (req.method !== 'GET') return;
  const url = new URL(req.url);
  if (url.origin !== location.origin) return;

  if (req.mode === 'navigate') {
    e.respondWith(fetch(req).catch(() => caches.match('/offline.html')));
    return;
  }
  if (esEstatico(url)) {
    e.respondWith(caches.open(VERSION).then(async cache => {
      const guardada = await cache.match(req);
      const red = fetch(req).then(r => { if (r.ok) cache.put(req, r.clone()); return r; }).catch(() => guardada);
      return guardada || red;
    }));
  }
});
