/**
 * Diablo Nightmare Edition & RetroHub Service Worker (PWA Offline Shell & Asset Cache)
 * Enables dedicated Diablo mobile PWA installability, fast startup, and offline gameplay.
 */

const CACHE_NAME = 'diablo-retrohub-v12-cache';

const CORE_ASSETS = [
    './',
    './index.html',
    './diablo-manifest.json',
    './manifest.json',
    './file-manager.js?v=tristram-112-v27',
    './shaders/nightmare2x.js?v=3',
    './shaders/nightmare2x.wgsl?v=2',
    './devilutionx.js?v=nightmare-hd-29',
    './devilutionx.wasm?v=nightmare-hd-29',
    './devilutionx.data?v=nightmare-hd-29',
    './assets/icons/diablo-icon-192.png',
    './assets/icons/diablo-icon-512.png',
    './assets/icons/diablo-icon-maskable-192.png',
    './assets/icons/diablo-icon-maskable-512.png',
    './assets/icons/diablo-apple-touch-icon.png',
    './assets/icons/icon-192.png',
    './assets/icons/icon-512.png',
    './assets/icons/icon-maskable-192.png',
    './assets/icons/icon-maskable-512.png',
    './assets/icons/apple-touch-icon.png',
    './assets/icons/favicon.png',
    './assets/icons/retrohub.svg',
    './assets/retro-nav/retro-nav.css?v=retro-hub-v10',
    './assets/retro-nav/retro-nav.js?v=retro-hub-v10',
    './assets/mobile-controls/virtual-gamepad.css?v=gb-v9',
    './assets/mobile-controls/virtual-gamepad.js?v=gb-v9',
    './assets/retro-pocket/retro-pocket.css?v=rp-v2',
    './assets/retro-pocket/retro-saves.js?v=rp-v1'
];

self.addEventListener('install', (event) => {
    self.skipWaiting();
    event.waitUntil(
        caches.open(CACHE_NAME).then((cache) => {
            return Promise.allSettled(
                CORE_ASSETS.map((asset) =>
                    cache.add(asset).catch((err) => {
                        console.warn('[Service Worker] Non-fatal precache miss:', asset, err);
                    })
                )
            );
        })
    );
});

self.addEventListener('activate', (event) => {
    event.waitUntil(
        caches.keys().then((cacheNames) => {
            return Promise.all(
                cacheNames.map((name) => {
                    if (name !== CACHE_NAME) {
                        return caches.delete(name);
                    }
                })
            );
        }).then(() => self.clients.claim())
    );
});

function isVersionedDiabloBinary(url) {
    const path = url.pathname;
    if (path.endsWith('/devilutionx.wasm') ||
        path.endsWith('/devilutionx.data') ||
        path.endsWith('/devilutionx.js') ||
        path.endsWith('/nightmare2x.js') ||
        path.endsWith('/nightmare2x.wgsl') ||
        path.endsWith('/spawn.mpq')) {
        return true;
    }
    return false;
}

self.addEventListener('fetch', (event) => {
    const request = event.request;
    if (request.method !== 'GET') return;

    const url = new URL(request.url);
    if (!url.protocol.startsWith('http') || url.origin !== self.location.origin) return;

    // 1. HTML navigations (including ?source=pwa): Network-First with Offline Cache Fallback
    if (request.mode === 'navigate' || url.pathname.endsWith('/') || url.pathname.endsWith('/index.html')) {
        event.respondWith(
            fetch(request)
                .then((networkResponse) => {
                    if (networkResponse && networkResponse.status === 200) {
                        const clone = networkResponse.clone();
                        caches.open(CACHE_NAME).then((cache) => {
                            cache.put(request, clone.clone());
                            if (url.search) {
                                cache.put(url.origin + url.pathname, clone);
                            }
                        });
                    }
                    return networkResponse;
                })
                .catch(() =>
                    caches.match(request)
                        .then((cached) => cached || caches.match(url.origin + url.pathname))
                        .then((cached) => cached || caches.match('./index.html'))
                )
        );
        return;
    }

    // 2. Versioned Diablo WASM/data/shaders/spawn.mpq: Cache-First for instant & offline PWA launch
    if (isVersionedDiabloBinary(url)) {
        event.respondWith(
            caches.open(CACHE_NAME).then((cache) => {
                return cache.match(request).then((cachedResponse) => {
                    if (cachedResponse) {
                        return cachedResponse;
                    }
                    return fetch(request).then((networkResponse) => {
                        if (networkResponse && networkResponse.status === 200) {
                            cache.put(request, networkResponse.clone());
                        }
                        return networkResponse;
                    });
                });
            })
        );
        return;
    }

    // 3. Core Shell UI Assets & Manifests: Stale-While-Revalidate
    if (url.pathname.includes('/assets/icons/') ||
        url.pathname.includes('/retro-nav.') ||
        url.pathname.includes('/virtual-gamepad.') ||
        url.pathname.endsWith('manifest.json')) {
        event.respondWith(
            caches.open(CACHE_NAME).then((cache) => {
                return cache.match(request).then((cachedResponse) => {
                    const fetchPromise = fetch(request).then((networkResponse) => {
                        if (networkResponse && networkResponse.status === 200) {
                            cache.put(request, networkResponse.clone());
                        }
                        return networkResponse;
                    }).catch(() => cachedResponse);
                    return cachedResponse || fetchPromise;
                });
            })
        );
        return;
    }

    // 4. Default: Network with Cache Fallback
    event.respondWith(
        fetch(request)
            .then((networkResponse) => {
                if (networkResponse && networkResponse.status === 200) {
                    const clone = networkResponse.clone();
                    caches.open(CACHE_NAME).then((cache) => cache.put(request, clone));
                }
                return networkResponse;
            })
            .catch(() => caches.match(request))
    );
});
