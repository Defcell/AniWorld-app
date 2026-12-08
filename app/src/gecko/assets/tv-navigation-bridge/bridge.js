(() => {
    'use strict';

    const navigation = window.AniWorldTv;
    if (!navigation) {
        return;
    }
    let connection = null;
    let toolbarInset = 0;
    function updateInset() {
        if (window !== window.top || !document.body) return;
        let spacer = document.getElementById('aniworld-native-dock-spacer');
        if (!spacer && toolbarInset > 0) {
            spacer = document.createElement('div');
            spacer.id = 'aniworld-native-dock-spacer';
            spacer.setAttribute('aria-hidden', 'true');
            spacer.style.cssText = 'display:block;flex-shrink:0;width:100%;pointer-events:none;clear:both';
            document.body.appendChild(spacer);
        }
        if (spacer) {
            spacer.style.height = (document.fullscreenElement ? 0 : toolbarInset) + 'px';
        }
        const styleId = 'aniworld-native-chat-clearance';
        let style = document.getElementById(styleId);
        const enabled = toolbarInset > 0 && !document.fullscreenElement &&
            (location.hostname === 'aniworld.to' || location.hostname.endsWith('.aniworld.to'));
        if (enabled) {
            document.documentElement.style.setProperty('--aniworld-app-dock-clearance', toolbarInset + 'px');
            if (!style) {
                style = document.createElement('style');
                style.id = styleId;
                style.textContent = `
                    #chat-root .chat-toggle,
                    #chat-root .chat-widget {
                        bottom: calc(var(--aniworld-app-dock-clearance) + 12px) !important;
                    }
                    #chat-root .chat-widget {
                        max-height: calc(100vh - var(--aniworld-app-dock-clearance) - 24px) !important;
                        max-height: calc(100dvh - var(--aniworld-app-dock-clearance) - 24px) !important;
                        max-width: calc(100vw - 24px) !important;
                    }
                `;
                (document.head || document.documentElement).appendChild(style);
            }
        } else {
            if (style) style.remove();
            document.documentElement.style.removeProperty('--aniworld-app-dock-clearance');
        }
    }
    const insetObserver = new MutationObserver(() => {
        if (toolbarInset > 0 && !document.getElementById('aniworld-native-dock-spacer')) updateInset();
    });
    if (document.body) insetObserver.observe(document.body, { childList: true });
    document.addEventListener('fullscreenchange', updateInset);


    function run(action, argument) {
        switch (action) {
            case 'toolbarInset':
                if (!/^[0-9]{1,3}$/.test(argument) || Number(argument) > 200) return false;
                toolbarInset = Number(argument); updateInset(); return true;
            case 'navigate': return navigation.navigate(argument);
            case 'selectionPoint': return navigation.selectionPoint();
            case 'activate': return navigation.activate();
            case 'isEditing': return navigation.isEditing();
            case 'dismiss': return navigation.dismiss() || navigation.finishEditing();
            case 'clearFocus':
                navigation.clearFocus();
                return true;
            default: return null;
        }
    }

    function connect() {
        if (connection) {
            return;
        }
        const port = browser.runtime.connectNative('tv-navigation');
        connection = port;
        port.onMessage.addListener(message => {
            if (connection !== port || !message || !Number.isSafeInteger(message.id)) {
                return;
            }
            let value = null;
            try {
                value = run(message.action, message.argument);
            } catch (error) {
                // The document may have changed between the input event and command.
            }
            if (message.id !== 0 && connection === port) {
                port.postMessage({ id: message.id, value });
            }
        });
        port.onDisconnect.addListener(() => {
            if (connection === port) {
                connection = null;
            }
        });
    }

    window.addEventListener('pageshow', connect);
    window.addEventListener('pagehide', () => {
        if (connection) {
            const port = connection;
            connection = null;
            port.disconnect();
        }
    });
    connect();
})();
