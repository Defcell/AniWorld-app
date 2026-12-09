(() => {
    'use strict';

    const navigation = window.AniWorldTv;
    if (!navigation) {
        return;
    }
    let connection = null;

    function run(action, argument) {
        switch (action) {
            case 'media': return window.AniWorldMedia ? window.AniWorldMedia.command(argument) : false;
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
