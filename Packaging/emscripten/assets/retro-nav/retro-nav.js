/**
 * Retro Hub Global Navigation & Quick Selector
 * Provides unified cross-game navigation across all WebAssembly retro experiences.
 */

(() => {
    'use strict';

    // Calculate relative path to root Packaging/emscripten/ directory
    function getRootRelativePath() {
        const path = window.location.pathname.toLowerCase();
        if (path.includes('/doom/') || path.includes('/wolf3d/') || path.includes('/gens/') || path.includes('/minixp/') || path.includes('/tinycore/') || path.includes('/quake/') || path.includes('/cavestory/') || path.includes('/nes/') || path.includes('/snes/') || path.includes('/n64/') || path.includes('/psx/') || path.includes('/psp/') || path.includes('/flash/') || path.includes('/gunblood/')) {
            return '../';
        }
        return './';
    }

    const BASE_PATH = getRootRelativePath();

    // Universal Mobile & Touchscreen Detection
    function isMobileDevice() {
        const ua = (navigator.userAgent || navigator.vendor || window.opera || '').toLowerCase();
        const isMobileUA = /android|webos|iphone|ipad|ipod|blackberry|iemobile|opera mini|mobile|crios|touch|silk|kindle|samsung|pixel/i.test(ua);
        const hasTouch = ('ontouchstart' in window) || (navigator.maxTouchPoints > 0) || (navigator.msMaxTouchPoints > 0);
        const isCoarse = window.matchMedia && window.matchMedia('(pointer: coarse)').matches;
        const isSmallScreen = window.innerWidth <= 1024;
        return isMobileUA || hasTouch || isCoarse || isSmallScreen;
    }

    // Complete Catalog for Desktop / PC
    const RETRO_CATALOG_DESKTOP = [
        {
            category: '🎮 SEGA 16-BIT (Motor Genesis Plus GX WASM)',
            items: [
                {
                    id: 'gens',
                    title: 'Sega Genesis & Mega Drive',
                    subtitle: 'Lector Universal de ROMs 16-bit • 60 FPS WASM',
                    badge: '📱 MÓVIL 60FPS',
                    badgeClass: 'badge-mobile',
                    icon: '🎮',
                    url: `${BASE_PATH}gens/index.html`,
                    activeMatcher: (p) => p.includes('/gens/')
                }
            ]
        },
        {
            category: '🔴 NINTENDO 8-BIT (Motor Nestopia WASM)',
            items: [
                {
                    id: 'nes',
                    title: 'Nintendo NES & Famicom',
                    subtitle: 'Lector Universal de ROMs .NES • Ciclo Exacto 60 FPS',
                    badge: '📱 8-BIT MÓVIL',
                    badgeClass: 'badge-mobile',
                    icon: '🔴',
                    url: `${BASE_PATH}nes/index.html`,
                    activeMatcher: (p) => p.includes('/nes/')
                }
            ]
        },
        {
            category: '🎮 NINTENDO 16-BIT (Motor Snes9x WASM)',
            items: [
                {
                    id: 'snes',
                    title: 'Super Nintendo (SNES)',
                    subtitle: 'Lector Universal .SFC / .SMC • Modo 7 • 60 FPS',
                    badge: '📱 16-BIT MÓVIL',
                    badgeClass: 'badge-mobile',
                    icon: '🎮',
                    url: `${BASE_PATH}snes/index.html`,
                    activeMatcher: (p) => p.includes('/snes/')
                }
            ]
        },
        {
            category: '💀 DOOM (Motor PrBoom WASM)',
            items: [
                {
                    id: 'doom-shareware',
                    title: 'DOOM 1 Shareware',
                    subtitle: 'Knee-Deep in the Dead (id Software 1993)',
                    badge: 'SHAREWARE',
                    badgeClass: 'badge-shareware',
                    icon: '🪖',
                    url: `${BASE_PATH}doom/index.html?game=doom1`,
                    activeMatcher: (p, q) => p.includes('/doom/') && (!q.get('game') || q.get('game') === 'doom1')
                },
                {
                    id: 'doom-freedoom1',
                    title: 'Freedoom: Phase 1',
                    subtitle: 'Campaña libre completa • 30 Niveles',
                    badge: 'OPEN SOURCE',
                    badgeClass: 'badge-open-source',
                    icon: '💀',
                    url: `${BASE_PATH}doom/index.html?game=freedoom1`,
                    activeMatcher: (p, q) => p.includes('/doom/') && q.get('game') === 'freedoom1'
                },
                {
                    id: 'doom-freedoom2',
                    title: 'Freedoom: Phase 2',
                    subtitle: 'Super Escopeta • 32 Niveles completos',
                    badge: 'OPEN SOURCE',
                    badgeClass: 'badge-open-source',
                    icon: '🔥',
                    url: `${BASE_PATH}doom/index.html?game=freedoom2`,
                    activeMatcher: (p, q) => p.includes('/doom/') && q.get('game') === 'freedoom2'
                }
            ]
        },
        {
            category: '🌋 3D FPS REVOLUTION (Motor TyrQuake WASM)',
            items: [
                {
                    id: 'quake1',
                    title: 'Quake 1: Episode 1',
                    subtitle: 'Dimension of the Doomed (id Software 1996)',
                    badge: 'SHAREWARE',
                    badgeClass: 'badge-shareware',
                    icon: '🌋',
                    url: `${BASE_PATH}quake/index.html`,
                    activeMatcher: (p) => p.includes('/quake/')
                }
            ]
        },
        {
            category: '🐺 FPS CLASSICS (Motor ECWolf WASM)',
            items: [
                {
                    id: 'wolf3d',
                    title: 'Wolfenstein 3D: Episodio 1',
                    subtitle: 'Escape from Castle Wolfenstein (1992)',
                    badge: 'SHAREWARE',
                    badgeClass: 'badge-shareware',
                    icon: '🐺',
                    url: `${BASE_PATH}wolf3d/index.html`,
                    activeMatcher: (p) => p.includes('/wolf3d/')
                }
            ]
        },
        {
            category: '🐰 INDIE ADVENTURE (Motor NXEngine WASM)',
            items: [
                {
                    id: 'cavestory',
                    title: 'Cave Story (Doukutsu)',
                    subtitle: 'Pixel Amaya • Aventura Completa en Inglés',
                    badge: 'FREEWARE',
                    badgeClass: 'badge-open-source',
                    icon: '🐰',
                    url: `${BASE_PATH}cavestory/index.html`,
                    activeMatcher: (p) => p.includes('/cavestory/')
                }
            ]
        },
        {
            category: '🕹️ NINTENDO 64-BIT (Motor Mupen64Plus 3D WASM)',
            items: [
                {
                    id: 'n64',
                    title: 'Nintendo 64 (N64)',
                    subtitle: 'Lector Universal .Z64 / .V64 / .N64 • WebGL2 3D',
                    badge: '⚠️ PC / 3D',
                    badgeClass: 'badge-shareware',
                    icon: '🕹️',
                    url: `${BASE_PATH}n64/index.html`,
                    activeMatcher: (p) => p.includes('/n64/')
                }
            ]
        },
        {
            category: '💿 SONY 32-BIT (Motor PCSX ReARMed 3D WASM)',
            items: [
                {
                    id: 'psx',
                    title: 'Sony PlayStation (PS1 / PSX)',
                    subtitle: 'Lector Universal .CUE / .BIN / .ISO / .CHD • WebGL2 3D',
                    badge: '⚠️ PC / 3D',
                    badgeClass: 'badge-shareware',
                    icon: '💿',
                    url: `${BASE_PATH}psx/index.html`,
                    activeMatcher: (p) => p.includes('/psx/')
                }
            ]
        },
        {
            category: '🎮 SONY PSP (Motor PPSSPP 3D WASM)',
            items: [
                {
                    id: 'psp',
                    title: 'Sony PlayStation Portable (PSP)',
                    subtitle: 'Lector Universal .ISO / .CSO / .PBP • WebGL2 3D 16:9',
                    badge: '⚠️ PC / 3D',
                    badgeClass: 'badge-shareware',
                    icon: '🎮',
                    url: `${BASE_PATH}psp/index.html`,
                    activeMatcher: (p) => p.includes('/psp/')
                }
            ]
        },
        {
            category: '⚔️ ACTION RPG (Motor DevilutionX WASM)',
            items: [
                {
                    id: 'diablo1',
                    title: 'Diablo 1: Tristram',
                    subtitle: 'DevilutionX Source Port (1996 Blizzard)',
                    badge: '💻 TECLADO PC',
                    badgeClass: 'badge-desktop-warning',
                    icon: '⚔️',
                    url: `${BASE_PATH}index.html`,
                    activeMatcher: (p) => !p.includes('/doom/') && !p.includes('/wolf3d/') && !p.includes('/gens/') && !p.includes('/minixp/') && !p.includes('/quake/') && !p.includes('/cavestory/') && !p.includes('/nes/') && !p.includes('/snes/') && !p.includes('/n64/') && !p.includes('/psx/') && !p.includes('/psp/') && !p.includes('/flash/') && !p.includes('/gunblood/')
                }
            ]
        },
        {
            category: '🤠 WESTERN DUELS (Nativo HTML5 / WebAudio)',
            items: [
                {
                    id: 'gunblood-reborn',
                    title: 'Gunblood Reborn',
                    subtitle: 'Quick-Draw Duelos • 8 Forajidos • Físicas 60 FPS',
                    badge: 'NATIVO 60FPS',
                    badgeClass: 'badge-wasm',
                    icon: '🤠',
                    url: `${BASE_PATH}gunblood/index.html`,
                    activeMatcher: (p) => p.includes('/gunblood/')
                }
            ]
        },
        {
            category: '⚡ FLASH CLASSICS (Motor Ruffle WASM)',
            items: [
                {
                    id: 'flash-hub',
                    title: 'Flash Arcade Clásicos',
                    subtitle: 'Colección de 18 Juegos • Ruffle WASM 60 FPS',
                    badge: 'FLASH WASM',
                    badgeClass: 'badge-wasm',
                    icon: '⚡',
                    url: `${BASE_PATH}flash/index.html`,
                    activeMatcher: (p, q) => p.includes('/flash/') && !q.get('game')
                },
                {
                    id: 'flash-boxhead',
                    title: 'Boxhead: 2Play Rooms',
                    subtitle: 'Supervivencia Zombie • 1 o 2 Jugadores',
                    badge: 'ZOMBIES',
                    badgeClass: 'badge-shareware',
                    icon: '🧟',
                    url: `${BASE_PATH}flash/index.html?game=boxhead-2play`,
                    activeMatcher: (p, q) => p.includes('/flash/') && q.get('game') === 'boxhead-2play'
                },
                {
                    id: 'flash-gunblood',
                    title: 'Gun Blood',
                    subtitle: 'Duelo de Western & Reflejos Rápidos',
                    badge: 'WESTERN',
                    badgeClass: 'badge-shareware',
                    icon: '🤠',
                    url: `${BASE_PATH}flash/index.html?game=gun-blood`,
                    activeMatcher: (p, q) => p.includes('/flash/') && q.get('game') === 'gun-blood'
                },
                {
                    id: 'flash-hardest',
                    title: "The World's Hardest Game",
                    subtitle: 'El Mítico Juego del Cuadradito Rojo',
                    badge: 'HABILIDAD',
                    badgeClass: 'badge-open-source',
                    icon: '🟥',
                    url: `${BASE_PATH}flash/index.html?game=worlds-hardest-game-1`,
                    activeMatcher: (p, q) => p.includes('/flash/') && q.get('game') === 'worlds-hardest-game-1'
                },
                {
                    id: 'flash-ricochet',
                    title: 'Ricochet Kills 1 & 2',
                    subtitle: 'Física y Balas Rebotantes',
                    badge: 'PUZZLE',
                    badgeClass: 'badge-open-source',
                    icon: '🎯',
                    url: `${BASE_PATH}flash/index.html?game=ricochet-kills-1`,
                    activeMatcher: (p, q) => p.includes('/flash/') && q.get('game') === 'ricochet-kills-1'
                }
            ]
        },
        {
            category: '🐧 VIRTUAL COMPUTING (Motor v86 VM)',
            items: [
                {
                    id: 'tinycore',
                    title: 'Tiny Core Linux 15.0 Desktop',
                    subtitle: 'Máquina Virtual x86 en Navegador',
                    badge: 'VIRTUAL PC',
                    badgeClass: 'badge-open-source',
                    icon: '🐧',
                    url: `${BASE_PATH}minixp/index.html`,
                    activeMatcher: (p) => p.includes('/minixp/') || p.includes('/tinycore/')
                }
            ]
        }
    ];

    // Filtered Catalog for Mobile Devices (Diablo Native Touch + 8/16-Bit Consoles)
    const RETRO_CATALOG_MOBILE = [
        {
            category: '🔥 DIABLO I & HELLFIRE (CONTROLES TÁCTILES NATIVOS)',
            items: [
                {
                    id: 'diablo',
                    title: 'Diablo I: Nightmare Edition',
                    subtitle: 'Mando Táctil Nativo + Toque Directo en Mundo',
                    badge: '📱 TÁCTIL NATIVO',
                    badgeClass: 'badge-mobile',
                    icon: '🔥',
                    url: `${BASE_PATH}index.html`,
                    activeMatcher: (p) => !p.includes('/doom/') && !p.includes('/wolf3d/') && !p.includes('/gens/') && !p.includes('/minixp/') && !p.includes('/tinycore/') && !p.includes('/quake/') && !p.includes('/cavestory/') && !p.includes('/nes/') && !p.includes('/snes/') && !p.includes('/n64/') && !p.includes('/psx/') && !p.includes('/psp/') && !p.includes('/flash/') && !p.includes('/gunblood/')
                }
            ]
        },
        {
            category: '📱 CONSOLAS CLÁSICAS MÓVILES (60 FPS)',
            items: [
                {
                    id: 'gens',
                    title: 'Sega Genesis & Mega Drive',
                    subtitle: '16-Bit • Mandos Táctiles Calibrados • 60 FPS',
                    badge: '16-BIT MÓVIL',
                    badgeClass: 'badge-mobile',
                    icon: '🎮',
                    url: `${BASE_PATH}gens/index.html`,
                    activeMatcher: (p) => p.includes('/gens/')
                },
                {
                    id: 'nes',
                    title: 'Nintendo NES & Famicom',
                    subtitle: '8-Bit • Mandos Táctiles Calibrados • 60 FPS',
                    badge: '8-BIT MÓVIL',
                    badgeClass: 'badge-mobile',
                    icon: '🔴',
                    url: `${BASE_PATH}nes/index.html`,
                    activeMatcher: (p) => p.includes('/nes/')
                },
                {
                    id: 'snes',
                    title: 'Super Nintendo (SNES)',
                    subtitle: '16-Bit • Modo 7 • Mandos Táctiles • 60 FPS',
                    badge: '16-BIT MÓVIL',
                    badgeClass: 'badge-mobile',
                    icon: '🎮',
                    url: `${BASE_PATH}snes/index.html`,
                    activeMatcher: (p) => p.includes('/snes/')
                }
            ]
        }
    ];

    let deferredInstallPrompt = null;

    window.addEventListener('beforeinstallprompt', (e) => {
        e.preventDefault();
        deferredInstallPrompt = e;
        const installBox = document.getElementById('retroPwaInstallSlot');
        if (installBox) {
            installBox.style.display = 'block';
        }
    });

    window.addEventListener('appinstalled', () => {
        deferredInstallPrompt = null;
        const installBox = document.getElementById('retroPwaInstallSlot');
        if (installBox) {
            installBox.innerHTML = `<div class="retro-pwa-installed">✅ RetroHub App Instalada en el Dispositivo</div>`;
            installBox.style.display = 'block';
        }
    });

    function registerServiceWorker() {
        if ('serviceWorker' in navigator && window.location.protocol.startsWith('http')) {
            window.addEventListener('load', () => {
                navigator.serviceWorker.register(`${BASE_PATH}sw.js`)
                    .then((reg) => {
                        console.log('[RetroHub PWA] Service Worker activo con scope:', reg.scope);
                    })
                    .catch((err) => {
                        console.warn('[RetroHub PWA] Fallo en Service Worker (no crítico):', err);
                    });
            });
        }
    }

    function createRetroNavHTML() {
        const currentPath = window.location.pathname.toLowerCase();
        const currentQuery = new URLSearchParams(window.location.search);
        const isMobile = isMobileDevice();
        const activeCatalog = isMobile ? RETRO_CATALOG_MOBILE : RETRO_CATALOG_DESKTOP;

        let categoriesHTML = '';
        for (const cat of activeCatalog) {
            let itemsHTML = '';
            for (const item of cat.items) {
                const isCurrent = item.activeMatcher ? item.activeMatcher(currentPath, currentQuery) : false;
                itemsHTML += `
                    <a href="${item.url}" class="retro-nav-item ${isCurrent ? 'current-game' : ''}" title="${item.title}">
                        <div class="retro-nav-icon">${item.icon}</div>
                        <div class="retro-nav-info">
                            <div class="retro-nav-title">${item.title}</div>
                            <div class="retro-nav-subtitle">${item.subtitle}</div>
                        </div>
                        <span class="retro-nav-badge ${isCurrent ? 'badge-active' : item.badgeClass}">${isCurrent ? 'JUGANDO' : item.badge}</span>
                    </a>
                `;
            }

            categoriesHTML += `
                <div class="retro-nav-category">
                    <div class="retro-nav-category-header">${cat.category}</div>
                    ${itemsHTML}
                </div>
            `;
        }

        const isStandalone = window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true;

        const pwaInstallHTML = isStandalone ? `
            <div class="retro-pwa-box" id="retroPwaInstallSlot" style="display: block;">
                <div class="retro-pwa-installed">⭐ RetroHub App Instalada</div>
            </div>
        ` : `
            <div class="retro-pwa-box" id="retroPwaInstallSlot" style="${deferredInstallPrompt ? 'display: block;' : 'display: block;'}">
                <button class="retro-pwa-btn" id="retroPwaInstallBtn" type="button" title="Instalar aplicación en tu pantalla de inicio">
                    <span class="retro-pwa-icon">📲</span>
                    <div class="retro-pwa-text">
                        <span class="retro-pwa-title">Instalar RetroHub (App Móvil)</span>
                        <span class="retro-pwa-sub">Acceso directo 60 FPS • Pantalla completa</span>
                    </div>
                    <span class="retro-pwa-action">INSTALAR</span>
                </button>
            </div>
        `;

        const footerText = isMobile 
            ? '📱 Consolas 100% Optimizadas para Mandos Táctiles a 60 FPS' 
            : '🧪 Próxima expansión: Heretic • Hexen • Catacomb • OpenTyrian';

        return `
            <div class="retro-nav-wrapper" id="retroNavWrapper">
                <button class="retro-nav-trigger" id="retroNavTrigger" type="button" aria-haspopup="true" aria-expanded="false" title="Catálogo de Juegos Nativos Retro">
                    <span>🎮 RETRO HUB</span>
                    <span class="nav-arrow">▼</span>
                </button>
                <a class="retro-nav-support" href="https://cafecito.app/ifernandez89" target="_blank" rel="noopener noreferrer"><span aria-hidden="true">&#9749;</span> Cafecito</a>
                <div class="retro-nav-dropdown" id="retroNavDropdown" role="menu">
                    ${pwaInstallHTML}
                    ${categoriesHTML}
                    <div class="retro-nav-footer">
                        ${footerText}
                    </div>
                </div>
            </div>
        `;
    }

    function initRetroNav() {
        // Ensure stylesheet is loaded
        if (!document.getElementById('retro-nav-css')) {
            const link = document.createElement('link');
            link.id = 'retro-nav-css';
            link.rel = 'stylesheet';
            link.href = `${BASE_PATH}assets/retro-nav/retro-nav.css?v=retro-hub-v10`;
            document.head.appendChild(link);
        }

        // Ensure generic 8/16-bit Virtual Gamepad is loaded for console pages (Diablo uses native SDL touch)
        if (BASE_PATH !== './' && !document.getElementById('virtual-gamepad-js') && !window._virtualGamepadLoaded) {
            window._virtualGamepadLoaded = true;
            const script = document.createElement('script');
            script.id = 'virtual-gamepad-js';
            script.src = `${BASE_PATH}assets/mobile-controls/virtual-gamepad.js?v=gb-v9`;
            document.head.appendChild(script);
        }

        // Find injection container (preferred: element with id="retro-nav-slot", or header-actions)
        let slot = document.getElementById('retro-nav-slot');
        if (!slot) {
            const headerActions = document.querySelector('.header-actions') || document.querySelector('header');
            if (headerActions) {
                slot = document.createElement('div');
                slot.id = 'retro-nav-slot';
                headerActions.insertBefore(slot, headerActions.firstChild);
            }
        }

        if (!slot) return;
        slot.innerHTML = createRetroNavHTML();

        const wrapper = document.getElementById('retroNavWrapper');
        const trigger = document.getElementById('retroNavTrigger');

        if (!wrapper || !trigger) return;

        trigger.addEventListener('click', (e) => {
            e.stopPropagation();
            const dropdown = document.getElementById('retroNavDropdown');
            const isActive = wrapper.classList.toggle('active');
            trigger.setAttribute('aria-expanded', isActive ? 'true' : 'false');
            if (isActive && dropdown) {
                const rect = trigger.getBoundingClientRect();
                if (rect.left < window.innerWidth / 2) {
                    dropdown.classList.add('align-left');
                    dropdown.classList.remove('align-right');
                } else {
                    dropdown.classList.add('align-right');
                    dropdown.classList.remove('align-left');
                }
                const availableHeight = window.innerHeight - rect.bottom - 24;
                if (availableHeight > 200) {
                    dropdown.style.maxHeight = `${Math.min(availableHeight, 650)}px`;
                }
            }
        });

        // PWA Install click handler
        const pwaInstallBtn = document.getElementById('retroPwaInstallBtn');
        if (pwaInstallBtn) {
            pwaInstallBtn.addEventListener('click', async (e) => {
                e.stopPropagation();
                if (deferredInstallPrompt) {
                    deferredInstallPrompt.prompt();
                    const choice = await deferredInstallPrompt.userChoice;
                    if (choice.outcome === 'accepted') {
                        console.log('[RetroHub PWA] Usuario aceptó la instalación');
                    }
                    deferredInstallPrompt = null;
                } else {
                    alert('Para instalar RetroHub:\n\n• En Android (Chrome/Brave/Edge): Tocá el menú de 3 puntos (⋮) arriba a la derecha y seleccioná "Instalar aplicación" o "Agregar a la pantalla principal".\n\n• En iPhone (Safari): Tocá el botón Compartir y seleccioná "Agregar al inicio".');
                }
            });
        }

        // Close when clicking outside
        document.addEventListener('click', (e) => {
            if (!wrapper.contains(e.target)) {
                wrapper.classList.remove('active');
                trigger.setAttribute('aria-expanded', 'false');
            }
        });

        // Close on Escape key
        window.addEventListener('keydown', (e) => {
            if (e.key === 'Escape' && wrapper.classList.contains('active')) {
                wrapper.classList.remove('active');
                trigger.setAttribute('aria-expanded', 'false');
                trigger.focus();
            }
        });

        registerServiceWorker();
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initRetroNav);
    } else {
        initRetroNav();
    }
})();

