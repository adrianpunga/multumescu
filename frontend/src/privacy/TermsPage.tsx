import { Link } from 'react-router-dom'
import { LegalPage } from './LegalPage'
import { controllerName, privacyContact, termsDate } from './privacyInformation'

export function TermsPage() {
  return <LegalPage title="Termeni și condiții" updatedAt={termsDate}>
    <p>Aceste condiții explică folosirea platformei Multumescu și regulile principale pentru conturi, anunțuri și tranzacții cu mulțumescuri.</p>
    <h2>1. Administratorul și rolul platformei</h2>
    <p>Multumescu este administrată de <strong>{controllerName}</strong>, persoană fizică. Ne poți contacta la <a href={`mailto:${privacyContact}`}>{privacyContact}</a>.</p>
    <p>Platforma facilitează recircularea obiectelor între utilizatori. Proprietarul publică un obiect, iar alt utilizator îl poate achiziționa cu mulțumescuri, fără un schimb direct între două obiecte. Obiectele cu valoare zero nu necesită mulțumescuri pentru achiziție.</p>
    <p>Multumescu nu este proprietarul obiectelor publicate de utilizatori și nu asigură transportul sau verificarea fizică a acestora. Descrierea, starea, dreptul de a oferi obiectul și condițiile predării sunt responsabilitatea participanților, fără a limita obligațiile legale ale administratorului.</p>
    <h2>2. Contul și accesul</h2>
    <p>Poți consulta catalogul fără cont. Publicarea, achizițiile, favoritele și mesajele necesită autentificare. Te poți conecta cu Google sau poți crea un cont cu e-mail și parolă, activat prin confirmarea adresei.</p>
    <p>Furnizează date corecte și folosește un cont asupra căruia ai drept de acces. Păstrează parola și linkurile de autentificare sau recuperare confidențiale. Anunță-ne dacă suspectezi acces neautorizat. Folosește platforma numai în condițiile în care ai capacitatea legală necesară pentru acțiunile întreprinse.</p>
    <p>Pentru publicarea unui obiect sunt necesare numele, prenumele și un e-mail în profil. Numărul de telefon și adresa poștală sunt opționale. O adresă de contact modificată în profil nu schimbă automat identitatea de autentificare sau adresa folosită pentru recuperarea contului.</p>
    <h2>3. Publicarea și conținutul anunțurilor</h2>
    <p>Publică numai obiecte pe care ai dreptul să le oferi. Titlul, descrierea, fotografiile, starea, categoria, localitatea și valoarea trebuie să prezinte corect obiectul. Menționează defectele cunoscute și informațiile importante pentru persoana interesată.</p>
    <p>Alege valoarea dintre opțiunile disponibile în formular. Înainte de confirmarea achiziției se verifică valoarea curentă; un anunț existent poate avea o valoare istorică diferită de opțiunile pentru publicări noi.</p>
    <p>Nu publica obiecte sau conținut ilegal, fraudulos, contrafăcut ori care încalcă drepturile altor persoane. Nu sunt permise hărțuirea, amenințările, spamul, încercările de obținere a parolelor sau atacurile asupra platformei. Nu include date personale ale altora fără un temei legitim.</p>
    <p>Păstrezi drepturile asupra conținutului tău. Prin publicare permiți afișarea și prelucrarea sa tehnică în măsura necesară funcționării platformei, inclusiv generarea miniaturilor fotografiilor, cu respectarea regulilor privind datele personale.</p>
    <h2>4. Mulțumescurile și bonusurile</h2>
    <p>Mulțumescurile sunt unități virtuale interne, utilizabile pentru obiectele din Multumescu. Valoarea unui anunț în mulțumescuri nu este o evaluare profesională a obiectului și nu stabilește un echivalent în lei.</p>
    <p>În funcționalitatea actuală nu există cumpărare de mulțumescuri cu bani, transfer liber între conturi sau retragere în bani. Soldul și istoricul operațiunilor pot fi consultate în portofel.</p>
    <p>Bonusurile pentru înregistrare, publicare sau completarea profilului depind de regulile active și de eligibilitatea acțiunii. Regulile pot fi configurate pentru acțiuni viitoare; nu garantăm un cuantum permanent. Bonusul pentru completarea profilului necesită și datele opționale cerute pentru acel bonus și se acordă o singură dată, nu la fiecare editare.</p>
    <p>Nu crea conturi sau tranzacții fictive și nu publica anunțuri înșelătoare pentru obținerea de bonusuri.</p>
    <h2>5. Coșul și confirmarea achiziției</h2>
    <p>Adăugarea în coș nu rezervă obiectul. Alt utilizator îl poate achiziționa înaintea ta. La confirmarea achiziției verificăm disponibilitatea, valoarea curentă și soldul necesar pentru întregul coș. Nu poți achiziționa propriul anunț.</p>
    <p>Dacă un obiect nu mai este disponibil, valoarea s-a modificat sau soldul este insuficient, trebuie să actualizezi coșul înainte de a continua. O încercare nereușită nu finalizează parțial achiziția obiectelor din acel coș.</p>
    <p>La achiziția reușită, mulțumescurile sunt debitate din soldul cumpărătorului, iar obiectul este rezervat pentru predare, fără o aprobare suplimentară a proprietarului. Proprietarul primește mulțumescurile după ce cumpărătorul confirmă primirea. Fluxul se aplică și obiectelor cu valoare zero.</p>
    <h2>6. Predarea, livrarea și anularea</h2>
    <p>Stabilește cu celălalt participant locul, momentul și modalitatea predării sau livrării, precum și eventualele cheltuieli de transport, înainte de a le accepta. Platforma nu oferă în prezent un flux integrat de curierat, asigurare a transportului sau retur.</p>
    <p>Cumpărătorul confirmă primirea numai după ce a primit și verificat obiectul. Confirmarea încheie fluxul de predare și acordă proprietarului mulțumescurile aferente.</p>
    <p>Înainte de confirmarea primirii, oricare dintre participanți poate anula tranzacția din interfață. Mulțumescurile debitate pentru achiziție sunt restituite cumpărătorului. După confirmarea primirii nu există o funcție de anulare sau restituire automată; pentru probleme, contactează-ne și discută cu celălalt participant.</p>
    <p>Aceste reguli descriu funcționarea aplicației și nu exclud drepturile sau obligațiile prevăzute de lege, inclusiv cele aplicabile raporturilor dintre profesioniști și consumatori, când este cazul.</p>
    <h2>7. Mesaje și siguranță</h2>
    <p>Poți întreba proprietarul despre obiect înainte de achiziție și poți coordona predarea prin mesageria platformei. Nu trimite parole, coduri de autentificare sau date de card. Verifică obiectul și evită solicitările suspecte de accesare a unor linkuri sau de plată în afara condițiilor convenite.</p>
    <p>Conversațiile pot rămâne disponibile participanților după ștergerea anunțului, cu indicația că anunțul nu mai este disponibil. Ștergerea anunțului nu șterge automat istoricul conversațiilor și operațiunile din portofel.</p>
    <h2>8. Sesizări și solicitări</h2>
    <p>Pentru conținut suspect, probleme ale unei tranzacții sau întrebări privind folosirea platformei, scrie la <a href={`mailto:${privacyContact}`}>{privacyContact}</a>. Include legătura către anunț sau tranzacție și o descriere concretă a problemei, fără parole sau alte secrete de autentificare.</p>
    <p>Sesizările sunt analizate manual. Nu există în prezent un mecanism automat de arbitraj, garanție a tranzacției sau rambursare pentru toate situațiile. Dacă soliciți clarificarea unei măsuri comunicate de administrator, poți răspunde la aceeași adresă de contact.</p>
    <h2>9. Disponibilitate și răspundere</h2>
    <p>Depunem eforturi pentru funcționarea platformei, dar pot exista întreruperi, mentenanță și erori. Nu garantăm disponibilitatea permanentă, corectitudinea tuturor anunțurilor sau îndeplinirea obligațiilor fiecărui participant. Aceste precizări nu înlătură răspunderea și drepturile care nu pot fi limitate prin lege.</p>
    <h2>10. Date personale și ștergerea contului</h2>
    <p><Link to="/privacy">Politica de confidențialitate</Link> explică folosirea datelor, iar <Link to="/cookies">pagina Cookies</Link> explică stocarea în browser. Poți <Link to="/data-deletion">solicita ștergerea contului și a datelor prin e-mail</Link>, inclusiv dacă nu te mai poți autentifica.</p>
    <p>Cererile de ștergere sunt analizate manual, inclusiv în raport cu tranzacțiile în curs și eventualele obligații de păstrare.</p>
    <h2>11. Modificări și lege aplicabilă</h2>
    <p>Publicăm pe această pagină condițiile actualizate și data revizuirii. Modificările care afectează drepturile sau condițiile unei tranzacții deja încheiate trebuie tratate cu respectarea legii; simpla actualizare a paginii nu schimbă retroactiv acele condiții.</p>
    <p>Se aplică dreptul român și normele obligatorii ale Uniunii Europene, fără limitarea protecției obligatorii de care utilizatorii beneficiază potrivit legii. Pentru întrebări sau soluționarea amiabilă a unei probleme, ne poți contacta la <a href={`mailto:${privacyContact}`}>{privacyContact}</a>.</p>
  </LegalPage>
}
