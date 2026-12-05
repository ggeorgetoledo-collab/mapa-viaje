const APP = 'ruta-austral-app-v18';
const TILES = 'ruta-austral-mapa-v1';
const ASSETS = ['./', './index.html', './manifest.json', './icon-192.png', './icon-512.png',
  'https://unpkg.com/leaflet@1.9.4/dist/leaflet.css', 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'];

self.addEventListener('install', e => {
  e.waitUntil(caches.open(APP).then(c => Promise.all(ASSETS.map(u => c.add(u).catch(() => {})))));
  self.skipWaiting();
});
self.addEventListener('activate', e => {
  e.waitUntil(caches.keys().then(ks => Promise.all(ks.filter(k => k !== APP && k !== TILES).map(k => caches.delete(k)))));
  self.clients.claim();
});

self.addEventListener('fetch', e => {
  if (e.request.method !== 'GET') return;
  const url = new URL(e.request.url);

  // Ruta por carretera: siempre en vivo (la app guarda el resultado por su cuenta).
  if (url.hostname === 'router.project-osrm.org') return;

  // Trozos de mapa: primero lo guardado; si no está, se descarga y se guarda para usarlo sin señal.
  if (url.hostname === 'tile.openstreetmap.org') {
    e.respondWith(caches.open(TILES).then(c => c.match(e.request).then(hit => hit || fetch(e.request).then(r => {
      if (r && (r.ok || r.type === 'opaque')) c.put(e.request, r.clone());
      return r;
    }).catch(() => new Response('', { status: 504 })))));
    return;
  }

  // Letras y Leaflet: lo guardado primero.
  if (/fonts\.(googleapis|gstatic)\.com$|^unpkg\.com$/.test(url.hostname)) {
    e.respondWith(caches.open(APP).then(c => c.match(e.request).then(hit => hit || fetch(e.request).then(r => {
      if (r && (r.ok || r.type === 'opaque')) c.put(e.request, r.clone());
      return r;
    }))));
    return;
  }

  // La app: red primero (para recibir mejoras); sin conexión, la copia guardada.
  if (url.origin === self.location.origin) {
    e.respondWith(fetch(e.request, { cache: 'no-cache' }).then(r => {
      if (r && r.status === 200) { const cl = r.clone(); caches.open(APP).then(c => c.put(e.request, cl)); }
      return r;
    }).catch(() => caches.match(e.request).then(hit => hit || caches.match('./index.html'))));
  }
});
