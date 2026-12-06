import { LegalPage } from './LegalPage'
import { privacyContact } from './privacyInformation'

export function DataDeletionPage() {
  return <LegalPage title="Ștergerea contului și a datelor">
    <p>Poți solicita ștergerea contului și a datelor personale prin e-mail, inclusiv dacă nu te mai poți autentifica.</p>
    <p>Scrie la <a className="privacy-email" href={`mailto:${privacyContact}`}>{privacyContact}</a>, preferabil de la adresa folosită la înregistrare sau la conectarea cu Google.</p>
    <h2>Cum este analizată cererea</h2>
    <ul>
      <li>Precizează adresa de e-mail asociată contului. Nu trimite parola, coduri de autentificare sau copii ale actelor de identitate.</li>
      <li>Putem solicita informații suplimentare strict necesare pentru verificarea identității. O adresă de contact modificată în profil nu dovedește singură deținerea contului.</li>
      <li>Analizăm datele asociate contului, inclusiv anunțurile și fotografiile, profilul, mesajele, notificările și istoricul tranzacțiilor și al portofelului.</li>
      <li>Dacă anumite date trebuie păstrate în baza unei obligații legale sau pentru apărarea unui drept, îți explicăm ce păstrăm și motivul. Tranzacțiile în curs sunt analizate separat.</li>
    </ul>
    <p>Îți răspundem fără întârzieri nejustificate, de regulă în cel mult o lună de la primirea cererii. Dacă este necesară o prelungire legală, te informăm în prima lună despre prelungire și motive.</p>
  </LegalPage>
}
