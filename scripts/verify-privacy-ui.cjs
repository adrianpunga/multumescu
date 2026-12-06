
const assert = require('node:assert/strict');
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const {chromium} = require(process.env.MULTUMESCU_PLAYWRIGHT || 'playwright');
const root = path.resolve(process.env.MULTUMESCU_UI_DIST || path.join(__dirname, '../frontend/dist'));
const outputDir = process.env.MULTUMESCU_UI_QA_OUTPUT || path.join(require('node:os').tmpdir(), 'multumescu-privacy-ui-qa');
fs.mkdirSync(outputDir,{recursive:true});
const mime = {'.html':'text/html','.js':'text/javascript','.css':'text/css','.png':'image/png','.jpg':'image/jpeg'};
const server = http.createServer((req,res) => {
  const relative = decodeURIComponent(new URL(req.url, 'http://localhost').pathname);
  const file = path.resolve(root, '.' + (relative === '/' ? '/index.html' : relative));
  if (!file.startsWith(root + path.sep)) {res.writeHead(403);res.end();return;}
  fs.readFile(file,(error,data) => {if(error){res.writeHead(404);res.end();return;}
    res.setHeader('Content-Type',mime[path.extname(file)] || 'application/octet-stream');res.end(data);});
});
(async () => {
  const liveUrl=process.env.MULTUMESCU_LIVE_URL;
  if(!liveUrl) await new Promise(resolve => server.listen(0,'127.0.0.1',resolve));
  const base = liveUrl ? liveUrl.replace(/\/$/,'') : 'http://127.0.0.1:' + server.address().port;
  const browser = await chromium.launch({headless:true,executablePath:process.env.MULTUMESCU_BROWSER_EXECUTABLE || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'});
  const page = await browser.newPage();
  const writes=[],errors=[];
  page.on('pageerror',error=>errors.push(error.message));
  if(liveUrl) page.on('request',req=>{if(req.method()!=='GET') writes.push(req.url());});
  if(!liveUrl) await page.route('**/api/v1/**',async route=>{
    const req=route.request();
    if(req.method()!=='GET') writes.push(req.url());
    if(new URL(req.url()).pathname==='/api/v1/auth/me') return route.fulfill({status:401,json:{status:401}});
    if(new URL(req.url()).pathname==='/api/v1/listing-price-options') return route.fulfill({json:[0,10,50,100,500]});
    return route.fulfill({json:{content:[],last:true,totalElements:0}});
  });
  try {
    for(const width of [320,375,768,1280]) {
      await page.setViewportSize({width,height:900});
      await page.goto(base+'/#/data-deletion');
      await page.getByRole('heading',{level:1}).waitFor();
      const article=page.locator('article');
      assert.equal(await article.locator('form,input,textarea,button').count(),0,'Deletion page must contain instructions only');
      assert.equal(await article.getByRole('link',{name:'multumescu@outlook.com',exact:true}).getAttribute('href'),'mailto:multumescu@outlook.com');
      assert((await article.innerText()).includes('Precizează adresa de e-mail asociată contului.'));
      assert(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),'No horizontal overflow at '+width);
      await page.screenshot({path:path.join(outputDir,'data-deletion-'+width+'.png'),fullPage:true});
    }
    for(const width of [320,375,700,768,1280]) {
      await page.setViewportSize({width,height:900});
      await page.goto(base);
      const footer=page.locator('.site-footer');
      await footer.scrollIntoViewIfNeeded();
      await footer.screenshot({path:path.join(outputDir,'footer-'+width+'.png')});
      const gridColumns=await footer.locator('.site-footer-top').evaluate(el=>getComputedStyle(el).gridTemplateColumns.split(' ').length);
      assert.equal(gridColumns,width<=700 ? 1 : 3);
      for(const link of await footer.locator('.site-footer-links a').all()) {
        const box=await link.boundingBox(); assert(box.height>=44,'Footer touch target');
      }
      for(const [label,hash,heading] of [
        ['Termeni și condiții','/terms','Termeni și condiții'],
        ['Confidențialitate','/privacy','Politica de confidențialitate'],
        ['Cookies','/cookies','Cookies și stocarea în browser'],
        ['Ștergerea datelor','/data-deletion','Ștergerea contului și a datelor']
      ]) {
        await footer.getByRole('link',{name:label,exact:true}).click();
        await page.getByRole('heading',{name:heading,level:1,exact:true}).waitFor();
        assert(page.url().endsWith('/#'+hash));
        assert.equal(await page.locator('h1').evaluate(el=>el===document.activeElement),true,'Route heading must receive focus');
        assert(await page.evaluate(()=>scrollY<5),'Footer navigation must reset scroll');
        assert(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),'No horizontal overflow '+hash+' '+width);
        assert.equal(await page.locator('.site-footer').getByText('Punga Adrian',{exact:false}).count(),1);
        if(hash==='/privacy') {
          assert(await page.locator('article').getByText('Punga Adrian',{exact:true}).count());
          assert.equal(await page.locator('article').getByRole('link',{name:'multumescu@outlook.com',exact:true}).first().getAttribute('href'),'mailto:multumescu@outlook.com');
        }
        if(hash==='/terms') {
          const text=await page.locator('article').innerText();
          assert(text.includes('Adăugarea în coș nu rezervă obiectul.'));
          assert(text.includes('după ce cumpărătorul confirmă primirea'));
          assert.equal(await page.locator('article').getByText('Punga Adrian',{exact:true}).count(),1);
        }
        if(hash==='/cookies') {
          assert(await page.locator('article').getByText('JSESSIONID',{exact:true}).count());
          assert((await page.locator('article').innerText()).includes('30 de minute'));
        }
      }
    }
    await page.goto(base);
    await page.locator('.account-menu > summary').click();
    await page.getByRole('button',{name:'Înregistrare | Conectare',exact:true}).click();
    const modal=page.getByRole('dialog');
    await modal.getByRole('link',{name:'Termeni și condiții',exact:true}).focus();
    await page.keyboard.press('Enter');
    await page.getByRole('heading',{name:'Termeni și condiții',level:1}).waitFor();
    assert(!await modal.isVisible(),'Terms link closes the authentication dialog');
    await page.locator('.site-footer').getByRole('link',{name:'Ștergerea datelor',exact:true}).click();
    assert(page.url().endsWith('/#/data-deletion'));
    assert.deepEqual(writes,[],'Legal information pages must not submit data to an API');
    assert.deepEqual(errors,[]);
    console.log((liveUrl ? 'LIVE '+base+' ' : '')+'PASS: anonymous instructions-only deletion page, correct contact link, no form or API writes, footer navigation, public legal pages, responsive footer/touch targets, keyboard auth-dialog navigation and route focus/scroll at widths 320/375/700/768/1280.');
  } finally {
    await browser.close();
    if(!liveUrl) await new Promise(resolve=>server.close(resolve));
  }
})().catch(error=>{console.error(error);process.exitCode=1;});
