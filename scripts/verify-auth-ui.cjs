
const assert = require('node:assert/strict');
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const {chromium} = require(process.env.MULTUMESCU_PLAYWRIGHT || 'playwright');
const root = path.resolve(process.env.MULTUMESCU_UI_DIST || path.join(__dirname, '../frontend/dist'));
const outputDir = process.env.MULTUMESCU_UI_QA_OUTPUT || path.join(require('node:os').tmpdir(), 'multumescu-auth-ui-qa');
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
  const page = await browser.newPage({viewport:{width:1280,height:900}});
  page.setDefaultTimeout(12000);
  const pageErrors = [];
  page.on('pageerror', error => pageErrors.push(error.message));
  let signedIn = false, acceptLogin = false, holdLogin, releaseLogin;
  const posted = [];
  await page.route('**/api/v1/**', async route => {
    const request = route.request(), endpoint = new URL(request.url()).pathname;
    if (endpoint === '/api/v1/auth/me') return route.fulfill({status:signedIn ? 200 : 401,json:signedIn ? {id:'11111111-1111-4111-8111-111111111111'} : {status:401}});
    if (endpoint === '/api/v1/auth/csrf') return route.fulfill({json:{headerName:'X-CSRF-TOKEN',token:'ui-test-csrf'}});
    if (endpoint.startsWith('/api/v1/auth/email/')) {
      const data = request.postDataJSON(); posted.push({endpoint,data});
      assert.equal(request.headers()['x-csrf-token'],'ui-test-csrf');
      if (endpoint.endsWith('/login')) {
        if (holdLogin) await holdLogin;
        if (acceptLogin) {signedIn=true;return route.fulfill({status:204});}
        return route.fulfill({status:401,json:{status:401}});
      }
      if (endpoint.endsWith('/reset') || endpoint.endsWith('/verify')) return route.fulfill({status:204});
      return route.fulfill({status:503,json:{status:503}});
    }
    if (endpoint === '/api/v1/listing-price-options') return route.fulfill({json:[0,10,50,100,500]});
    return route.fulfill({json:{content:[],totalElements:0,last:true,count:0,unreadCount:0,balance:'0',entries:[]}});
  });
  const modal = page.getByRole('dialog');
  const open = async () => {
    await page.locator('.account-menu > summary').click();
    await page.getByRole('button',{name:'Înregistrare | Conectare',exact:true}).click();
    await modal.waitFor({state:'visible'});
  };
  try {
    await page.goto(base);
    await open();
    assert.equal(await modal.getByRole('heading',{name:'Bine ai venit!'}).count(),1);
    assert.equal(await modal.getByRole('button',{name:'Conectare',exact:true}).getAttribute('aria-pressed'),'true');
    assert.equal(await modal.getByRole('link',{name:'Continuă cu Google'}).getAttribute('href'),'/oauth2/authorization/google');
    const desktopBounds = await modal.boundingBox();
    assert(Math.abs(desktopBounds.x + desktopBounds.width/2 - 640) < 2, 'Dialog must be horizontally centered');
    assert(desktopBounds.y >= 16, 'Dialog must have vertical breathing room');
    await page.screenshot({path:path.join(outputDir,'auth-desktop.png')});
    await page.setViewportSize({width:375,height:812});
    const bounds = await modal.boundingBox();
    assert(bounds && bounds.x >= 0 && bounds.x + bounds.width <= 375);
    assert(await modal.evaluate(el => el.scrollWidth <= el.clientWidth));
    assert.equal(await modal.locator('input[type=email]').evaluate(el => getComputedStyle(el).fontSize),'16px');
    await page.screenshot({path:path.join(outputDir,'auth-mobile.png')});
    await modal.getByLabel('E-mail',{exact:true}).fill('ui@example.invalid');
    await modal.getByLabel('Parolă',{exact:true}).fill('TestPassword123');
    await modal.getByRole('button',{name:'Arată parola',exact:true}).click();
    assert.equal(await modal.getByLabel('Parolă',{exact:true}).getAttribute('type'),'text');
    assert.equal(await modal.getByLabel('Parolă',{exact:true}).inputValue(),'TestPassword123');
    await modal.getByRole('button',{name:'Cont nou',exact:true}).click();
    assert.equal(await modal.getByLabel('E-mail',{exact:true}).inputValue(),'ui@example.invalid');
    assert.equal(await modal.getByLabel('Parolă',{exact:true}).inputValue(),'');
    assert.equal(await modal.getByLabel('Parolă',{exact:true}).getAttribute('type'),'password');
    await modal.getByLabel('Parolă',{exact:true}).fill('TestPassword123');
    await modal.getByRole('button',{name:'Creează cont',exact:true}).click();
    await modal.getByRole('alert').waitFor();
    assert.equal(await modal.getByRole('status').count(),0);
    await modal.getByRole('button',{name:'Conectare',exact:true}).click();
    await modal.getByRole('button',{name:'Ai uitat parola?',exact:true}).click();
    await modal.getByRole('button',{name:'Trimite linkul de resetare',exact:true}).click();
    await modal.getByRole('alert').waitFor();
    await page.keyboard.press('Escape');
    await modal.waitFor({state:'hidden'});
    await open();
    assert.equal(await modal.getByRole('button',{name:'Conectare',exact:true}).getAttribute('aria-pressed'),'true');
    assert.equal(await modal.getByLabel('E-mail',{exact:true}).inputValue(),'');
    assert.equal(await modal.getByRole('alert').count(),0);
    const urlBeforeVisitor = page.url();
    await modal.getByRole('button',{name:'Explorează ca vizitator'}).click();
    await modal.waitFor({state:'hidden'});
    assert.equal(page.url(),urlBeforeVisitor);
    await page.goto(base+'/#/auth/reset/'+'a'.repeat(43));
    await page.getByLabel('Parolă nouă',{exact:true}).fill('ReplacementPassword123');
    await page.getByRole('button',{name:'Salvează parola',exact:true}).click();
    await page.getByRole('status').filter({hasText:'Parola a fost schimbată'}).waitFor();
    assert.equal(posted.at(-1).data.token,'a'.repeat(43));
    await page.getByRole('button',{name:'Înapoi la conectare'}).click();
    await page.getByLabel('E-mail',{exact:true}).fill('ui@example.invalid');
    await page.getByLabel('Parolă',{exact:true}).fill('TestPassword123');
    await page.getByRole('button',{name:'Intră în cont',exact:true}).click();
    await page.getByRole('alert').waitFor();
    assert.deepEqual(Object.keys(posted.at(-1).data).sort(),['email','password']);
    await page.goto(base);
    await open();
    await modal.getByLabel('E-mail',{exact:true}).fill('ui@example.invalid');
    await modal.getByLabel('Parolă',{exact:true}).fill('TestPassword123');
    acceptLogin = true;
    holdLogin = new Promise(resolve => {releaseLogin = resolve;});
    const pendingLogin = page.waitForRequest(request => request.url().endsWith('/auth/email/login'));
    await modal.getByRole('button',{name:'Intră în cont',exact:true}).click();
    await pendingLogin;
    assert(await modal.getByRole('button',{name:'Cont nou',exact:true}).isDisabled());
    await modal.getByRole('button',{name:'Închide',exact:true}).click();
    await modal.waitFor({state:'hidden'});
    await open();
    releaseLogin();
    await page.locator('.account-logout').waitFor({state:'attached'});
    assert(await modal.isVisible(),'Old login must not close a newly opened modal');
    assert.deepEqual(pageErrors,[]);
    console.log('PASS: desktop/mobile layout, native dialog, password visibility, mode reset, SMTP failure, guest context, reset token payload, CSRF and close-during-login session reconciliation.');
  } finally {
    await browser.close();
    await new Promise(resolve => server.close(resolve));
  }
})().catch(error => {console.error(error);process.exitCode=1;});
