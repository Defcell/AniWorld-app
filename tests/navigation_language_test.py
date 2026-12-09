from pathlib import Path
from playwright.sync_api import sync_playwright
script=(Path(__file__).resolve().parents[1]/'app/src/gecko/assets/tv-navigation-bridge/bridge.js').read_text()
fixture='''<html lang="de"><body><button id="languageDropdown">Deutsch</button></body></html>'''
stub='''window.AniWorldTv={navigate:()=>true};window.sent=[];window.ports=[];window.browser={runtime:{connectNative:()=>{const p={postMessage:m=>sent.push(m),onMessage:{addListener:f=>p.receive=f},onDisconnect:{addListener:f=>p.closed=f},disconnect:()=>p.closed()};ports.push(p);return p;}}};'''
with sync_playwright() as p:
 browser=p.chromium.launch(executable_path='/usr/bin/chromium',headless=True,args=['--no-sandbox','--disable-dev-shm-usage'])
 for host in ['aniworld.to','www.aniworld.to','player.example','aniworld.to.evil.example']:
  page=browser.new_page();page.route('**/*',lambda route:route.fulfill(body=fixture,content_type='text/html'))
  page.goto('https://'+host+'/');page.evaluate(stub);page.evaluate(script)
  if host in ['aniworld.to','www.aniworld.to']:
   assert page.evaluate('sent')==[{'type':'language','language':'de'}]
   page.evaluate("document.documentElement.lang='en-GB'");page.wait_for_function("sent.length===2")
   assert page.evaluate('sent[1].language')=='en'
   page.evaluate("document.documentElement.lang='fr'");page.wait_for_timeout(20)
   assert page.evaluate('sent.length')==2
   page.evaluate("document.documentElement.lang='de'");page.wait_for_function('sent.length===3')
   page.evaluate("window.dispatchEvent(new Event('pagehide'));document.documentElement.lang='en'")
   page.wait_for_timeout(20);assert page.evaluate('sent.length')==3
   page.evaluate("window.dispatchEvent(new Event('pageshow'))")
   assert page.evaluate('sent[3].language')=='en'
   page.evaluate("ports[ports.length-1].receive({id:42,action:'navigate',argument:'right'})")
   assert page.evaluate('sent[sent.length-1]')=={'id':42,'value':True}
  else:assert page.evaluate('sent')==[]
  page.close()
 browser.close()
print('Language bridge: DE/EN changes, region tags, unsupported languages, history restore, origin isolation and navigation commands OK.')
