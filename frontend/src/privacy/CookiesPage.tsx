import { Link } from 'react-router-dom'
import { LegalPage } from './LegalPage'

export function CookiesPage() {
  return <LegalPage title="Cookies și stocarea în browser">
    <p>Multumescu folosește o sesiune pentru autentificare și spațiul local al browserului pentru a păstra coșul. Aceste tehnologii au scopuri diferite.</p>
    <h2>Cookie-ul de sesiune</h2>
    <p>Cookie-ul de sesiune al aplicației, numit în mod obișnuit <code>JSESSIONID</code>, leagă browserul de sesiunea de autentificare. Este necesar pentru conectare și pentru protejarea operațiunilor efectuate în cont. Nu conține parola și nu poate fi citit de codul paginii.</p>
    <p>Este un cookie de sesiune al browserului, transmis prin HTTPS. Sesiunea server expiră după 30 de minute de inactivitate. Deconectarea închide sesiunea; comportamentul browserului privind restaurarea sesiunilor poate varia.</p>
    <h2>Coșul salvat în browser</h2>
    <p>Coșul este păstrat în stocarea locală a browserului, separat pentru fiecare cont. Nu este un cookie și nu este un instrument de publicitate. Rămâne salvat după deconectare și nu are un termen automat de expirare.</p>
    <p>Poți elimina produsele din coș sau poți șterge datele site-ului din setările browserului. Ștergerea datelor locale nu șterge contul și nu anulează achizițiile efectuate. Pe un dispozitiv comun, deconectează-te după utilizare.</p>
    <h2>Servicii externe</h2>
    <p>Serviciile externe pentru acces și securitate, autentificare, fotografii de profil și fonturile interfeței pot primi date tehnice precum adresa IP și informații despre browser. Încărcarea fonturilor poate implica solicitări externe inclusiv atunci când nu te autentifici. Unele servicii pot utiliza propriile tehnologii de securitate.</p>
    <p>Cookie-urile serviciilor de autentificare sunt gestionate de furnizorii respectivi. Poți solicita informații despre serviciile utilizate la adresa de contact din politica de confidențialitate.</p>
    <h2>Controlul din browser</h2>
    <p>Poți bloca sau șterge cookie-urile și datele locale din setările browserului. Blocarea cookie-ului de sesiune împiedică autentificarea, iar blocarea stocării locale poate împiedica păstrarea coșului.</p>
    <p>În aplicație nu sunt implementate cookie-uri de analiză a audienței sau publicitate și nu există categorii opționale de cookies pe care să le activezi. Dacă introducem asemenea funcții, vom actualiza această pagină și mecanismul de alegere înainte de activarea lor.</p>
    <p>Pentru informații despre datele personale și contact, consultă <Link to="/privacy">Politica de confidențialitate</Link>.</p>
  </LegalPage>
}
