import { useEffect, useRef, type ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { ArrowLeft } from 'lucide-react'
import { policyDate } from './privacyInformation'

export function LegalPage({title, children, className = '', updatedAt = policyDate}:{title:string; children:ReactNode; className?:string; updatedAt?:string}) {
  const heading = useRef<HTMLHeadingElement>(null)
  useEffect(() => {
    const previousTitle = document.title
    document.title = `${title} | Multumescu`
    heading.current?.focus({preventScroll:true})
    window.scrollTo({top:0, behavior:'instant'})
    return () => { document.title = previousTitle }
  }, [title])
  return <article className={`privacy-page legal-page ${className}`}>
    <Link className="back" to="/"><ArrowLeft size={18} aria-hidden="true"/> Înapoi la catalog</Link>
    <h1 ref={heading} tabIndex={-1}>{title}</h1>
    <p className="legal-updated">Ultima actualizare: {updatedAt}</p>
    {children}
    <nav className="legal-related" aria-label="Informații conexe">
      <Link to="/terms">Termeni și condiții</Link>
      <Link to="/privacy">Confidențialitate</Link>
      <Link to="/cookies">Cookies</Link>
      <Link to="/data-deletion">Ștergerea datelor</Link>
    </nav>
  </article>
}
