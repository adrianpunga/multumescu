import { Link } from 'react-router-dom'
import { LegalPage } from './LegalPage'
import { controllerName, privacyContact } from './privacyInformation'

export function PrivacyPolicyPage() {
  return <LegalPage title="Politica de confidențialitate">
    <p>Aici explicăm ce date folosește Multumescu, de ce sunt necesare și cum poți solicita accesul, corectarea sau ștergerea lor.</p>
    <h2>1. Cine răspunde de datele tale</h2>
    <p>Operatorul datelor este <strong>{controllerName}</strong>, persoană fizică, administrator al platformei Multumescu. Pentru întrebări și exercitarea drepturilor tale, scrie la <a href={`mailto:${privacyContact}`}>{privacyContact}</a>.</p>
    <h2>2. Ce date folosim și de unde provin</h2>
    <ul>
      <li><strong>Cont:</strong> adresa de e-mail, identificatorul intern și datele necesare autentificării. Pentru Google primim identificatorul contului și informațiile de profil autorizate, inclusiv numele, e-mailul și, când este disponibilă, fotografia. Nu primim parola contului Google. Parolele conturilor cu e-mail sunt păstrate sub formă derivată criptografic, nu în clar.</li>
      <li><strong>Profil:</strong> nume, prenume, e-mail de contact și, dacă alegi să le completezi, număr de telefon și adresă pentru ridicare sau livrare.</li>
      <li><strong>Activitate:</strong> anunțuri, fotografii, localitate, categorie, stare, valoare în mulțumescuri, favorite, mesaje, notificări, rezervări, achiziții, confirmări de primire și operațiuni ale portofelului.</li>
      <li><strong>Date tehnice:</strong> adresa IP și informații ale solicitărilor către platformă, necesare conectării, protejării conturilor și diagnosticării erorilor. Furnizorii infrastructurii pot prelucra informații despre browser și dispozitiv.</li>
    </ul>
    <p>Datele provin din informațiile introduse de tine, autentificarea aleasă și utilizarea serviciului. Numele, prenumele și un e-mail sunt necesare pentru publicare. Telefonul și adresa poștală sunt opționale. Fără un cont poți consulta catalogul, dar nu poți publica, cumpăra sau trimite mesaje.</p>
    <h2>3. De ce prelucrăm datele</h2>
    <p>Administrarea contului, publicarea anunțurilor, mesageria și tranzacțiile solicitate de tine sunt necesare furnizării serviciului, în baza art. 6 alin. (1) lit. b GDPR. Protejarea conturilor, prevenirea abuzurilor și investigarea problemelor se bazează pe interesul legitim de a menține platforma sigură, în limitele drepturilor tale (lit. f). Solicitările privind drepturile tale sunt gestionate pentru îndeplinirea obligațiilor legale (lit. c).</p>
    <p>Nu folosim în prezent instrumente de publicitate comportamentală sau de analiză a audienței în aplicație. Nu folosim profilarea pentru decizii automate cu efect juridic ori similar semnificativ. Soldul și regulile platformei sunt verificate automat pentru funcțiile solicitate, cum ar fi achiziția și bonusurile.</p>
    <h2>4. Cine poate vedea informațiile</h2>
    <p>Anunțurile și fotografiile sunt publice. Evită includerea parolelor, actelor de identitate sau a altor informații personale sensibile în conținut. Mesajele sunt accesibile participanților, iar informațiile profilului, portofelului și notificărilor sunt protejate prin autentificare și autorizare. Participanții unei tranzacții pot vedea numele celeilalte persoane și informațiile necesare fluxului. Administratorul poate accesa datele necesare operării, asistenței și soluționării cererilor.</p>
    <h2>5. Categorii de destinatari</h2>
    <p>Pentru funcționarea platformei folosim servicii de autentificare, comunicare prin e-mail, găzduire, securitate și afișare a interfeței. Furnizorii acestor servicii pot prelucra datele necesare funcției îndeplinite, precum date de identificare, adrese de e-mail și informații tehnice despre conexiune.</p>
    <p>În funcție de serviciile utilizate, prelucrarea poate implica transferuri în afara Spațiului Economic European. Ne poți contacta pentru informații despre destinatarii concreți și garanțiile aplicabile datelor tale.</p>
    <h2>6. Cât timp păstrăm datele</h2>
    <p>Păstrăm datele contului și activității pentru funcționarea serviciului cât timp contul este utilizat. Platforma nu șterge automat conturile inactive. Poți solicita ștergerea oricând; cererea este analizată manual, inclusiv pentru tranzacții sau predări în curs.</p>
    <p>Unele date pot necesita păstrare pentru îndeplinirea unei obligații legale ori constatarea, exercitarea sau apărarea unui drept. Îți comunicăm motivele aplicabile și categoriile vizate în răspunsul la cerere. Ștergerea unui anunț nu șterge automat istoricul conversațiilor și al portofelului. Mesajele de contact sunt păstrate cât este necesar soluționării cererii și justificării răspunsului.</p>
    <h2>7. Drepturile și opțiunile tale</h2>
    <p>În condițiile legii, poți solicita accesul, rectificarea, ștergerea, restricționarea sau portabilitatea datelor și te poți opune prelucrării bazate pe interes legitim. Dacă o prelucrare se bazează pe consimțământ, îl poți retrage fără a afecta prelucrarea anterioară retragerii.</p>
    <p>Poți modifica datele de profil în cont. Pentru alte solicitări scrie la <a href={`mailto:${privacyContact}`}>{privacyContact}</a>. Răspundem fără întârzieri nejustificate, de regulă în cel mult o lună; dacă este necesară o prelungire legală, te informăm în prima lună despre motive. Putem verifica identitatea proporțional cu cererea.</p>
    <p><Link to="/data-deletion">Vezi cum poți solicita ștergerea contului și a datelor.</Link> Poți depune o plângere la <a href="https://www.dataprotection.ro/">ANSPDCP</a>.</p>
    <h2>8. Cookies și actualizări</h2>
    <p><Link to="/cookies">Pagina Cookies</Link> explică sesiunea de autentificare și stocarea coșului în browser. Publicăm modificările acestei politici pe această pagină, cu data actualizării.</p>
  </LegalPage>
}
