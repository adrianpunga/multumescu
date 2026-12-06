import { Link } from 'react-router-dom'
import { controllerName, privacyContact } from './privacyInformation'

export function SiteFooter({brandImage}:{brandImage:string}) {
  return <footer className="site-footer">
    <div className="site-footer-top">
      <div className="site-footer-brand">
        <Link className="brand" to="/" aria-label="Multumescu — pagina principală"><span className="brand-symbol" aria-hidden="true"><img src={brandImage} alt=""/></span>multumescu</Link>
        <p>Lucrurile bune merg mai departe.</p>
        <p>Dă mai departe ce nu mai folosești și găsește ceva de care ai nevoie.</p>
      </div>
      <nav className="site-footer-links" aria-labelledby="footer-platform">
        <h2 id="footer-platform">Platformă</h2>
        <Link to="/">Explorează donațiile</Link>
      </nav>
      <nav className="site-footer-links" aria-labelledby="footer-information">
        <h2 id="footer-information">Informații și contact</h2>
        <Link to="/terms">Termeni și condiții</Link>
        <Link to="/privacy">Confidențialitate</Link>
        <Link to="/cookies">Cookies</Link>
        <Link to="/data-deletion">Ștergerea datelor</Link>
        <a href={`mailto:${privacyContact}`}>Contact</a>
      </nav>
    </div>
    <div className="site-footer-bottom">
      <p><strong>Operator:</strong> {controllerName}<span aria-hidden="true"> · </span><a href={`mailto:${privacyContact}`}>{privacyContact}</a></p>
      <p>© {new Date().getFullYear()} Multumescu</p>
    </div>
  </footer>
}
