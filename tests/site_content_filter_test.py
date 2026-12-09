"""Exercise the shared content filter against synthetic pages, without external traffic."""
import functools
import re
import threading
import unittest
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parents[1]
class Fixture(BaseHTTPRequestHandler):
    def log_message(self, *_): pass
    def do_GET(self):
        if self.path == '/frame':
            body='<p id="frame-promo">Besuche HelloPorn!</p><p id="frame-safe">Anime bleibt sichtbar.</p>'
        else:
            body='''<main id="content"><h1>AniWorld</h1><nav><a id="safe-link" href="/anime">Serien</a><a id="bad-link" href="https://helloporn.example/">Jetzt besuchen</a></nav>
<p id="promo">Besuche auch HelloPorn für mehr Inhalte.</p><div id="split">Hello <b>Porn</b> besuchen</div>
<a id="label-link" href="/info">Mehr über HelloPorn erfahren</a><img id="image-promo" alt="Hello Porn" src="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7">
<button id="event-promo" onclick="window.open('https://helloporn.example/')">Besuchen</button><input id="event-input-promo" type="button" value="Besuchen" onclick="window.open('https://helloporn.example/')"><p id="safe-copy">Normale Serienbeschreibung.</p><video id="player" controls></video><textarea id="draft">HelloPorn</textarea>
<script>window.fixtureScript = 'HelloPorn';</script><div id="dynamic"></div><iframe id="frame" src="http://localhost:PORT/frame"></iframe></main>'''.replace('PORT',str(self.server.server_port))
        data=body.encode();self.send_response(200);self.send_header('Content-Type','text/html; charset=utf-8');self.send_header('Content-Length',str(len(data)));self.end_headers();self.wfile.write(data)

class ContentFilterTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.server=ThreadingHTTPServer(('127.0.0.1',0),Fixture);threading.Thread(target=cls.server.serve_forever,daemon=True).start()
        cls.playwright=sync_playwright().start();cls.browser=cls.playwright.chromium.launch(executable_path='/usr/bin/chromium',headless=True,args=['--no-sandbox','--disable-dev-shm-usage'])
    @classmethod
    def tearDownClass(cls):
        cls.browser.close();cls.playwright.stop();cls.server.shutdown();cls.server.server_close()
    def setUp(self):
        self.context=self.browser.new_context();self.context.add_init_script(path=str(ROOT/'app/src/main/assets/hello-porn-filter.js'))
        self.context.route('**/*',lambda route:route.continue_() if route.request.url.startswith(('http://127.0.0.1:','http://localhost:','data:')) else route.abort())
        self.page=self.context.new_page();self.page.goto(f'http://127.0.0.1:{self.server.server_port}/',wait_until='load')
    def tearDown(self): self.context.close()
    def test_promotions_removed_without_removing_series_or_inputs(self):
        self.page.wait_for_function("!document.querySelector('#promo,#split,#label-link,#bad-link,#image-promo,#event-promo,#event-input-promo')")
        for selector in ['#content','#safe-link','#safe-copy','#player','#draft']:self.assertEqual(self.page.locator(selector).count(),1)
        self.assertEqual(self.page.locator('#draft').input_value(),'HelloPorn')
        self.assertEqual(self.page.evaluate('window.fixtureScript'),'HelloPorn')
        self.assertFalse(re.search(r'hello[\s._-]*porn\b',self.page.locator('body').inner_text(),re.I))
    def test_late_text_and_split_inline_changes_are_removed(self):
        self.page.evaluate("document.querySelector('#dynamic').innerHTML='<div id=late>Hello<b id=part>Planet</b></div><p id=zero>Hello\\u200bPorn</p>'")
        self.page.evaluate("document.querySelector('#part').firstChild.nodeValue='Porn'")
        self.page.wait_for_function("!document.querySelector('#late,#zero')")
        self.page.evaluate("document.body.appendChild(document.createTextNode('Anfang HelloPorn Ende'))")
        self.page.wait_for_function("!document.body.innerText.includes('HelloPorn')")
        self.assertIn('Anfang',self.page.locator('body').inner_text())
    def test_cross_origin_frame_and_url_policy(self):
        frame=self.page.frame_locator('#frame');frame.locator('#frame-safe').wait_for();self.assertEqual(frame.locator('#frame-promo').count(),0)
        result=self.page.evaluate("""() => {
          const blocks=window.AniWorldSiteContentFilter.blocks;
          return [blocks('https://helloporn.example/'),blocks('https://redirect.example/?next=https%3A%2F%2Fhelloporn.example%2F'),blocks('https://aniworld.to/?search=helloporn'),blocks('https://hellopornish.example/'),blocks('https://aniworld.to/anime/stream/test')];
        }""")
        self.assertEqual(result,[True,True,False,False,False])

if __name__=='__main__':unittest.main()
