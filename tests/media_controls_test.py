"""Real HTML5 video tests for controls, iframe routing and per-episode resume."""
import functools
import re
import subprocess
import tempfile
import threading
import unittest
from http.server import BaseHTTPRequestHandler,ThreadingHTTPServer
from pathlib import Path
from playwright.sync_api import sync_playwright
ROOT=Path(__file__).resolve().parents[1]
class Fixture(BaseHTTPRequestHandler):
    video=b''
    def log_message(self,*_):pass
    def do_GET(self):
        if self.path.startswith('/video'):
            data=self.video;mime='video/webm'
        else:
            video='<video id="video" width="320" height="180" preload="auto" src="/video.webm"></video>'
            if self.path.startswith('/embedded'):body=f'<iframe id="frame" width="640" height="360" src="http://localhost:{self.server.server_port}/episode-frame"></iframe>'
            elif self.path.startswith('/late'):body='<div id="slot"></div>'
            else:body=video
            data=('<!doctype html><meta charset=utf-8><title>Media fixture</title>'+body).encode();mime='text/html; charset=utf-8'
        total=len(data);start=0;end=total-1;partial=False
        if mime=='video/webm' and self.headers.get('Range'):
            match=re.fullmatch(r'bytes=(\d+)-(\d*)',self.headers['Range'])
            if match:start=int(match[1]);end=min(int(match[2]),end) if match[2] else end;partial=True
        self.send_response(206 if partial else 200);self.send_header('Content-Type',mime)
        if mime=='video/webm':self.send_header('Accept-Ranges','bytes')
        if partial:self.send_header('Content-Range',f'bytes {start}-{end}/{total}')
        self.send_header('Content-Length',str(end-start+1));self.end_headers();self.wfile.write(data[start:end+1])
class MediaControlsTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.directory=tempfile.TemporaryDirectory();clip=Path(cls.directory.name)/'video.webm'
        subprocess.run(['ffmpeg','-hide_banner','-loglevel','error','-f','lavfi','-i','color=c=black:s=320x180:r=2:d=60','-an','-c:v','libvpx','-b:v','40k','-y',str(clip)],check=True)
        Fixture.video=clip.read_bytes();cls.server=ThreadingHTTPServer(('127.0.0.1',0),Fixture);threading.Thread(target=cls.server.serve_forever,daemon=True).start()
        cls.playwright=sync_playwright().start();cls.browser=cls.playwright.chromium.launch(executable_path='/usr/bin/chromium',headless=True,args=['--no-sandbox','--disable-dev-shm-usage'])
    @classmethod
    def tearDownClass(cls):cls.browser.close();cls.playwright.stop();cls.server.shutdown();cls.server.server_close();cls.directory.cleanup()
    def setUp(self):
        self.context=self.browser.new_context();self.context.add_init_script(path=str(ROOT/'app/src/main/assets/tv-media.js'));self.page=self.context.new_page()
    def tearDown(self):self.context.close()
    def load(self,path='/episode-1'):
        self.page.goto(f'http://127.0.0.1:{self.server.server_port}'+path,wait_until='load')
    def ready(self):self.page.wait_for_function("document.querySelector('video').readyState>=1")
    def test_seek_clamps_and_pause_all(self):
        self.load();self.ready();self.page.evaluate("document.querySelector('video').currentTime=20")
        self.assertTrue(self.page.evaluate("AniWorldMedia.command('forward')"));self.assertAlmostEqual(self.page.locator('video').evaluate('(v)=>v.currentTime'),30,delta=.2)
        self.page.evaluate("AniWorldMedia.command('backward')");self.assertAlmostEqual(self.page.locator('video').evaluate('(v)=>v.currentTime'),20,delta=.2)
        self.page.evaluate("document.querySelector('video').currentTime=4;AniWorldMedia.command('backward')");self.assertAlmostEqual(self.page.locator('video').evaluate('(v)=>v.currentTime'),0,delta=.2)
        self.page.evaluate("document.querySelector('video').play()");self.page.wait_for_function("!document.querySelector('video').paused")
        self.page.evaluate("AniWorldMedia.command('pauseAll')");self.assertTrue(self.page.locator('video').evaluate('(v)=>v.paused'))
    def test_resume_survives_reload_and_isolated_between_episodes(self):
        self.load();self.ready();self.page.evaluate("const v=document.querySelector('video');v.currentTime=20;v.dispatchEvent(new Event('pause'))")
        self.page.reload(wait_until='load');self.ready();self.page.wait_for_function("document.querySelector('video').currentTime>=19")
        self.assertTrue(self.page.locator('video').evaluate('(v)=>v.paused'))
        self.load('/episode-2');self.ready();self.assertLess(self.page.locator('video').evaluate('(v)=>v.currentTime'),1)
        self.load('/episode-1');self.ready();self.page.wait_for_function("document.querySelector('video').currentTime>=19")
        self.page.evaluate("const v=document.querySelector('video');v.currentTime=59;v.dispatchEvent(new Event('pause'))")
        self.page.reload(wait_until='load');self.ready();self.assertLess(self.page.locator('video').evaluate('(v)=>v.currentTime'),1)
    def test_controls_route_into_cross_origin_player(self):
        self.load('/embedded');frame=self.page.frame_locator('#frame');frame.locator('video').wait_for()
        self.page.wait_for_function('AniWorldMedia.state().available')
        self.assertTrue(self.page.evaluate("AniWorldMedia.command('forward')"))
        self.page.wait_for_timeout(100)
        self.assertAlmostEqual(frame.locator('video').evaluate('(v)=>v.currentTime'),10,delta=.3)
        frame.locator('video').evaluate('(v)=>v.play()');self.page.wait_for_function('AniWorldMedia.state().playing')
        self.page.evaluate("AniWorldMedia.command('pauseAll')");self.page.wait_for_function('!AniWorldMedia.state().playing')
        self.assertTrue(frame.locator('video').evaluate('(v)=>v.paused'))
    def test_late_video_and_invalid_commands(self):
        self.load('/late');self.assertFalse(self.page.evaluate("AniWorldMedia.command('forward')"))
        self.page.evaluate("document.querySelector('#slot').innerHTML='<video width=320 height=180 preload=auto src=/video.webm></video>'")
        self.ready();self.assertTrue(self.page.evaluate('AniWorldMedia.state().available'))
        self.assertFalse(self.page.evaluate("AniWorldMedia.command('arbitrary-code')"))
if __name__=='__main__':unittest.main()
