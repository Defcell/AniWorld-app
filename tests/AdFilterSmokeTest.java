package de.aniworld.tv;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;

public final class AdFilterSmokeTest {
    public static void main(String[] args) throws Exception {
        String filters = String.join("\n",
                "[Adblock Plus 1.1]",
                "! Fixture",
                "example.org##.advert",
                "||ads.example^",
                "@@||ads.example/essential/",
                "@@||unfiltered.example^$document",
                "||video.example/advert-track/*/banner^",
                "/advertising/*/asset.js|",
                "|https://precise.example/Advertisement$match-case",
                "||bad-window.example^$popup",
                "||bad-redirect.example^$document,domain=example.org|~member.example.org",
                "||visitor-metrics.example^$third-party",
                "||narrow-type.example^$script",
                "||rewrite.example^$rewrite=abp-resource:blank-js",
                "/unsafe-regex.*$/",
                "||trigger.example^$~popup");
        AdFilter filter = AdFilter.load(new ByteArrayInputStream(filters.getBytes(StandardCharsets.UTF_8)));

        expect(true, filter, "sub.ads.example", "/banner", "example.org", false, false);
        expect(false, filter, "notads.example", "/banner", "example.org", false, false);
        expect(false, filter, "ads.example.net", "/banner", "example.org", false, false);
        expect(false, filter, "example.org", "/?next=ads.example", "example.org", false, false);
        expect(false, filter, "ads.example", "/essential/client.js", "example.org", false, false);
        expect(false, filter, "ads.example", "/banner", "unfiltered.example", false, false);
        expect(false, filter, "ads.example", "/banner", "example.org", true, false);
        expect(true, filter, "ads.example", "/banner", "example.org", true, true);
        expect(false, filter, "ads.example", "/essential/index.html", "example.org", true, true);
        expect(true, filter, "ads.example", ":443/banner", "example.org", false, false);
        expect(true, filter, "ads.example", "./banner", "example.org", false, false);
        expect(true, filter, "video.example", "/advert-track/sponsor/banner?x", "example.org", false, false);
        expect(false, filter, "video.example", "/advert-track/sponsor/banner.jpg", "example.org", false, false);
        expect(true, filter, "images.example", "/advertising/sponsor/asset.js", "example.org", false, false);
        expect(false, filter, "images.example", "/advertising/sponsor/asset.js/raw", "example.org", false, false);
        expect(true, filter, "precise.example", "/Advertisement", "example.org", false, false);
        expect(false, filter, "precise.example", "/advertisement", "example.org", false, false);
        expect(true, filter, "bad-window.example", "/", "example.org", true, true);
        expect(false, filter, "bad-window.example", "/", "example.org", true, false);
        expect(false, filter, "bad-window.example", "/", "example.org", false, false);
        expect(true, filter, "bad-redirect.example", "/", "www.example.org", true, false);
        expect(false, filter, "bad-redirect.example", "/", "member.example.org", true, false);
        expect(false, filter, "bad-redirect.example", "/", "another.example", true, false);
        expect(true, filter, "visitor-metrics.example", "/", "another.example", false, false);
        expect(false, filter, "visitor-metrics.example", "/", "www.visitor-metrics.example", false, false);
        expect(false, filter, "narrow-type.example", "/script.js", "example.org", false, false);
        expect(false, filter, "rewrite.example", "/script.js", "example.org", false, false);
        expect(false, filter, "example.org", "/unsafe-regex", "example.org", false, false);
        expect(false, filter, "trigger.example", "/", "example.org", true, true);

        if (args.length > 0) {
            AdFilter snapshot = AdFilter.load(new FileInputStream(args[0]));
            expect(true, snapshot, "llvpn.com", "/", "aniworld.to", true, true);
            expect(true, snapshot, "ueuee.com", "/", "aniworld.to", true, true);
            expect(true, snapshot, "doubleclick.net", "/", "aniworld.to", true, true);
            expect(false, snapshot, "aniworld.to", "/", "aniworld.to", true, false);
            expect(false, snapshot, "aniworld.to", "/ajax/search", "aniworld.to", false, false);
        }
        System.out.println("AdFilter smoke checks passed.");
    }

    private static void expect(boolean expected, AdFilter filter, String host, String path,
            String pageHost, boolean mainFrame, boolean popup) {
        String url = "https://" + host + path;
        boolean actual = filter.blocks(host, url, pageHost, mainFrame, popup);
        if (actual != expected) {
            throw new AssertionError(url + " from " + pageHost + " mainFrame=" + mainFrame
                    + " popup=" + popup + ": expected " + expected + ", got " + actual);
        }
    }
}
