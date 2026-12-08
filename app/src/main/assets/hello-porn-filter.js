(function (global) {
    "use strict";

    if (global.AniWorldSiteContentFilter) return;

    const brandHost = /(^|\.)hello[.-]?porn(\.|$)/i;
    const brandPath = /(^|[^a-z0-9])hello[._ -]?porn($|[^a-z0-9])/i;
    const brandLabel = /^hello[._ -]?porn$/i;

    function parseHttp(value, base) {
        if (typeof value !== "string" || !value.trim()) return null;

        const input = value.trim();
        try {
            const url = new URL(!base && input.startsWith("//") ? "https:" + input : input, base);
            return url.protocol === "https:" || url.protocol === "http:" ? url : null;
        } catch (_) {
            return null;
        }
    }

    function hasBrand(url) {
        if (brandHost.test(url.hostname)) return true;

        let path = url.pathname;
        try {
            path = decodeURIComponent(path);
        } catch (_) {}
        return brandPath.test(path);
    }

    function blocks(value, base) {
        const url = parseHttp(value, base);
        if (!url) return false;
        if (hasBrand(url)) return true;

        for (const match of url.searchParams.values()) {
            const target = parseHttp(match);
            if (target && hasBrand(target)) return true;
        }
        return false;
    }

    global.AniWorldSiteContentFilter = {blocks};

    if (!global.document || !/^https?:$/.test(global.location.protocol)) return;

    const attributes = ["href", "src", "srcset", "data-src", "data-href", "poster", "action"];
    const links = "a,area,button,[role=link]";
    const candidates = links + ",iframe,img,source,video,audio,script,form,[data-href]";
    const documents = new WeakSet();
    const frames = new WeakSet();

    function removeBrandItem(element) {
        const parent = element.parentElement;
        if (parent && parent.localName === "li" && parent.children.length === 1
                && parent.textContent.trim() === element.textContent.trim()) {
            parent.remove();
        } else {
            element.remove();
        }
    }

    function inspect(element) {
        if (!element || !element.matches || !element.matches(candidates)) return;

        if (element.matches(links) && brandLabel.test(element.textContent.trim())) {
            removeBrandItem(element);
            return;
        }
        for (const attribute of attributes) {
            const value = element.getAttribute(attribute);
            if (!value) continue;

            const matches = attribute === "srcset"
                ? value.split(",").some(entry => blocks(entry.trim().split(/\s+/, 1)[0], element.baseURI))
                : blocks(value, element.baseURI);
            if (matches) {
                removeBrandItem(element);
                return;
            }
        }

        if (element.localName === "iframe" && !frames.has(element)) {
            frames.add(element);
            const inspectFrame = () => {
                try {
                    const content = element.contentDocument;
                    if (content) watch(content);
                } catch (_) {}
            };
            element.addEventListener("load", inspectFrame);
            inspectFrame();
        }
    }

    function scan(node) {
        inspect(node);
        if (node.querySelectorAll) {
            node.querySelectorAll(candidates).forEach(inspect);
        }
    }

    function watch(document) {
        if (documents.has(document)) return;

        documents.add(document);
        scan(document);
        const observer = new MutationObserver(changes => {
            for (const change of changes) {
                if (change.type === "attributes") {
                    inspect(change.target);
                    continue;
                }

                const element = change.target.nodeType === 1
                    ? change.target : change.target.parentElement;
                if (element) inspect(element.closest(links));
                change.addedNodes.forEach(scan);
            }
        });
        observer.observe(document, {
            subtree: true,
            childList: true,
            characterData: true,
            attributes: true,
            attributeFilter: attributes
        });
    }

    watch(global.document);
})(typeof globalThis !== "undefined" ? globalThis : window);
