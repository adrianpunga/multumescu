
const assert = require('node:assert/strict');
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const {chromium} = require(process.env.MULTUMESCU_PLAYWRIGHT || 'playwright');
const root = path.resolve(process.env.MULTUMESCU_UI_DIST || path.join(__dirname, '../frontend/dist'));
const outputDir = process.env.MULTUMESCU_UI_QA_OUTPUT || path.join(require('node:os').tmpdir(), 'multumescu-mobile-form-qa');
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
  await new Promise(resolve => server.listen(0,'127.0.0.1',resolve));
  const base = 'http://127.0.0.1:' + server.address().port;
  const browser = await chromium.launch({headless:true,executablePath:process.env.MULTUMESCU_BROWSER_EXECUTABLE || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe'});
  const page = await browser.newPage();
  const item = {id:'11111111-1111-4111-8111-111111111111',title:'Scaun de bucătărie',description:'Un scaun din lemn în stare bună.',category:'Furniture',condition:'GOOD',priceCredits:50,locality:'București',version:0};
  await page.route('**/api/v1/**', route => {
    const endpoint = new URL(route.request().url()).pathname;
    let json = {content:[],totalElements:0,last:true,count:0};
    if(endpoint.endsWith('/auth/me')) json = {id:'ui-owner',administrator:false};
    if(endpoint.endsWith('/profile')) json = {email:'ui@example.invalid',details:{firstName:'Ana',lastName:'Popescu'}};
    if(endpoint.endsWith('/listing-price-options')) json = [0,10,50,100,500];
    if(endpoint.endsWith('/listings/mine')) json = {content:[item],totalElements:1,last:true};
    if(endpoint.endsWith('/photos')) json = [];
    return route.fulfill({json});
  });
  async function checkGeometry(selector,width) {
    const violations = await page.locator(selector).evaluate(form => {
      const box = form.getBoundingClientRect();
      return [...form.querySelectorAll('input,textarea,select,button.button')].filter(el => {
        const b=el.getBoundingClientRect();
        return b.width && (b.left < box.left-1 || b.right > box.right+1);
      }).map(el => el.outerHTML.slice(0,100));
    });
    assert.deepEqual(violations,[],selector+' fields must stay inside their form at '+width);
    assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), 'Page must not overflow horizontally at '+width);
  }
  try {
    for(const width of [320,375,430,768,1280]) {
      await page.setViewportSize({width,height:900});
      await page.goto(base+'/#/publish');
      await page.locator('input[name=title]').waitFor();
      await page.getByRole('combobox',{name:'Valoare în mulțumescuri'}).selectOption('50');
      await page.locator('input[type=file]').setInputFiles({name:'fotografie-cu-un-nume-lung-pentru-verificarea-incadrarii-pe-telefon.png',mimeType:'image/png',buffer:Buffer.from('fixture')});
      await checkGeometry('.form-page form',width);
      const columns = await page.locator('.form-grid').evaluate(el => getComputedStyle(el).gridTemplateColumns.split(' ').length);
      assert.equal(columns,width<=620?1:2);
      if(width===375 || width===1280) await page.screenshot({path:path.join(outputDir,'publish-'+width+'.png'),fullPage:true});
      await page.goto(base+'/#/profile');
      await page.locator('input[name=firstName]').waitFor();
      await checkGeometry('.form-page form',width);
      await page.goto(base+'/#/my-listings');
      await page.getByRole('button',{name:'Editează',exact:true}).click();
      await page.locator('.owned-form input[name=title]').waitFor();
      await checkGeometry('.owned-form',width);
      assert.equal(await page.locator('.form-grid').evaluate(el => getComputedStyle(el).gridTemplateColumns.split(' ').length),width<=620?1:2);
      if(width===375) await page.screenshot({path:path.join(outputDir,'edit-mobile.png'),fullPage:true});
      await page.getByRole('button',{name:'Gestionează fotografiile',exact:true}).click();
      await page.locator('.owned-form input[type=file]').waitFor();
      await checkGeometry('.owned-form',width);
    }
    console.log('PASS: publish, profile, listing edit and photo upload remain contained at 320,375,430,768,1280px; mobile single column and desktop two columns. Fixture-only browser checks, no application data changed.');
  } finally { await browser.close(); await new Promise(resolve => server.close(resolve)); }
})().catch(error => {console.error(error);process.exitCode=1;});