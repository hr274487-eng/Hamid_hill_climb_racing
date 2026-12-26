// Hill Climbing - Service Worker (PWABuilder & Offline First)
const CACHE_NAME = 'hill-climbing-v1';

const PRECACHE_ASSETS = [
  './',
  './index.html',
  './manifest.json',
  './favicon.ico',
  './apple-touch-icon.png',
  './icon.svg',
  './icons/icon-192.png',
  './icons/icon-512.png',
  './icons/icon-192-maskable.png',
  './icons/icon-512-maskable.png',
];

// Install: Cache core assets and activate immediately
self.addEventListener('install', (event) => {
  event.waitUntil(
    caches
      .open(CACHE_NAME)
      .then((cache) => cache.addAll(PRECACHE_ASSETS))
      .then(() => self.skipWaiting())
  );
});

// Activate: Clean up old caches
self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((cacheNames) =>
        Promise.all(
          cacheNames.map((name) => {
            if (name !== CACHE_NAME) {
              return caches.delete(name);
            }
          })
        )
      )
  );
});

// Fetch: Cache first, then network fallback. Always cache successful responses.
self.addEventListener('fetch', (event) => {
  const request = event.request;

  // Only handle GET requests
  if (request.method !== 'GET') return;

  const url = request.url;
  // Skip non-http(s) schemes
  if (!url.startsWith('http')) return;

  // Never intercept Vite development, HMR, internal modules, or backend API routes
  if (
    url.includes('/@') ||
    url.includes('?t=') ||
    url.includes('?import') ||
    url.includes('/node_modules/') ||
    url.includes('/api/') ||
    url.includes('hot-update') ||
    url.includes('localhost:3000') ||
    url.includes('127.0.0.1:3000') ||
    url.includes('ais-dev-')
  ) {
    return;
  }

  event.respondWith(
    caches.match(request).then((cachedResponse) => {
      if (cachedResponse) {
        // Return from cache, but update cache in background for mutable assets
        fetch(request)
          .then((networkResponse) => {
            if (networkResponse && networkResponse.status === 200) {
              const responseClone = networkResponse.clone();
              caches.open(CACHE_NAME).then((cache) => {
                cache.put(request, responseClone);
              });
            }
          })
          .catch(() => {
            // Offline - ignore background refresh failure
          });

        return cachedResponse;
      }

      // Not in cache - fetch from network and store in cache
      return fetch(request)
        .then((networkResponse) => {
          if (!networkResponse || networkResponse.status !== 200 || networkResponse.type === 'opaque') {
            return networkResponse;
          }

          const responseClone = networkResponse.clone();
          caches.open(CACHE_NAME).then((cache) => {
            cache.put(request, responseClone);
          });

          return networkResponse;
        })
        .catch(() => {
          // If offline and requesting navigation, fallback to cached index.html
          if (request.mode === 'navigate') {
            return caches.match('./index.html') || caches.match('/');
          }
        });
    })
  );
});
