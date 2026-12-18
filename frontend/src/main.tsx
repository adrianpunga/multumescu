import { Fragment, useEffect, useLayoutEffect, useMemo, useState, useRef, useId, type FormEvent } from 'react'
import { createRoot } from 'react-dom/client'
import { HashRouter, Link, Route, Routes, useParams, useSearchParams, useNavigate, useLocation } from 'react-router-dom'
import { Eye, EyeOff, Heart, LayoutGrid, ArrowDown, ArrowLeft, ArrowRight, ArrowUpRight, Bell, Check, ChevronDown, ClipboardList, Image as ImageIcon, LogOut, MapPin, MessageCircle, Package, Plus, Repeat2, RotateCw, ShoppingCart, UserRound, Wallet as WalletIcon } from 'lucide-react'
import './style.css'
import { DataDeletionPage } from './privacy/DataDeletionPage'
import { PrivacyPolicyPage } from './privacy/PrivacyPolicyPage'
import { CookiesPage } from './privacy/CookiesPage'
import { TermsPage } from './privacy/TermsPage'
import { SiteFooter } from './privacy/SiteFooter'
const brandReference = new URL('./brand-reference.jpg', import.meta.url).href
type Listing = {id:string; title:string; description:string; category:string; condition:string; locality:string; priceCredits:number; coverPhotoUrl:string; version:number}
type Page = {content:Listing[]; totalElements:number; last:boolean}
type Photo = {id:string; imageUrl:string; thumbnailUrl:string}
const conditions: Record<string,string> = {NEW:'Nou',LIKE_NEW:'Ca nou',GOOD:'În stare bună',FAIR:'Stare acceptabilă',NEEDS_REPAIR:'Necesită reparații'}

async function request<T>(url:string, init?:RequestInit):Promise<T> {
  const response = await fetch(url, init)
  if (!response.ok) {
    if (response.status === 401 && !url.startsWith('/api/v1/auth/email/')) {
      window.dispatchEvent(new Event('multumescu-session-expired'))
    }
    if (response.status === 409 && url === '/api/v1/reservation-requests/checkout') {
      const problem = await response.json().catch(() => null)
      const conflicts:Record<string,string> = {
        'The listing is no longer available.':'Un produs nu mai este disponibil. Scoate-l din coș și încearcă din nou.',
        'The listing price changed.':'Prețul unui produs s-a schimbat. Redeschide anunțul și adaugă-l din nou în coș.',
        'A sold listing cannot be modified.':'Anunțul vândut nu mai poate fi modificat.',
        'Insufficient wallet balance.':'Soldul nu mai este suficient pentru această achiziție.',
      }
      if (problem && conflicts[problem.detail]) throw new Error(conflicts[problem.detail])
    }
    if (response.status === 400) {
      const problem = await response.json().catch(() => null)
      if (Array.isArray(problem?.allowedPrices)) {
        throw Object.assign(new Error(problem.detail), {status:400, allowedPrices:problem.allowedPrices})
      }
    }
    const messages: Record<number,string> = {
      400:'Verifică datele introduse.', 401:'Autentifică-te pentru a continua.',
      403:'Nu ai permisiunea să faci această modificare.', 404:'Elementul nu a fost găsit.',
      412:'Anunțul a fost modificat. Reîncarcă pagina și încearcă din nou.',
      429:'Prea multe încercări. Așteaptă câteva minute și încearcă din nou.',
      503:'Serviciul nu este disponibil momentan. Încearcă din nou mai târziu.',
      413:'Fișierul este prea mare.', 415:'Alege o fotografie JPEG sau PNG.',
    }
    throw Object.assign(new Error(messages[response.status] ?? 'Cererea nu a reușit. Încearcă din nou.'), {status:response.status})
  }
  return response.status === 204 ? undefined as T : response.json()
}

async function write<T>(url:string, body:BodyInit | undefined, headers:Record<string,string> = {}, method = 'POST') {
  const csrf = await request<{headerName:string; token:string}>('/api/v1/auth/csrf')
  return request<T>(url, {method, body, headers:{...headers,[csrf.headerName]:csrf.token}})
}

function useData<T>(url:string | undefined, revision = 0) {
  const [state,setState] = useState<{url?:string; data?:T; error?:string}>({})
  useEffect(() => {
    const controller = new AbortController()
    setState({url})
    if (!url) return
    request<T>(url,{signal:controller.signal}).then(data => setState({url,data}), error => {
      if (!controller.signal.aborted) setState({url,error:error.message})
    })
    return () => controller.abort()
  },[url,revision])
  return state.url === url ? state : {}
}

function Picture({src,alt}:{src:string;alt:string}) {
  const [failed,setFailed] = useState(false)
  return failed ? <div className="placeholder"><ImageIcon aria-label="Fotografie indisponibilă"/></div> :
    <img src={src} alt={alt} onError={() => setFailed(true)}/>
}

const categories = [
  'Furniture', 'Home & Kitchen', 'Clothing & Accessories', 'Books & Media',
  'Toys & Games', 'Electronics', 'Sports & Outdoors', 'Tools & Garden', 'Other',
]
const categoryLabels: Record<string,string> = {
  'Furniture':'Mobilă', 'Home & Kitchen':'Casă & Bucătărie', 'Clothing & Accessories':'Haine & Accesorii',
  'Books & Media':'Cărți & Media', 'Toys & Games':'Jocuri & Jucării', 'Electronics':'Electronice',
  'Sports & Outdoors':'Sport & Activități în aer liber', 'Tools & Garden':'Scule & Grădină', 'Other':'Altele',
}

const categoryIllustrationPositions = [
  '0% 0%', '50% 0%', '100% 0%', '0% 50%', '100% 50%', '50% 50%',
  '0% 100%', '50% 100%', '100% 100%',
]

function CategorySelect({value = '', filter = false}:{value?:string; filter?:boolean}) {
  const options = value && !categories.includes(value) ? [...categories, value] : categories
  return <select name="category" defaultValue={value} required={!filter}>
    <option value="">{filter ? 'Toate categoriile' : 'Alege categoria'}</option>
    {options.map(category => <option key={category} value={category}>{categoryLabels[category] ?? category}</option>)}
  </select>
}


function usePriceOptions(enabled = true) {
  const [revision, setRevision] = useState(0)
  const {data:values, error} = useData<number[]>(enabled ? '/api/v1/listing-price-options' : undefined, revision)
  return {values, error, reload:() => setRevision(value => value + 1)}
}

function ListingPriceSelect({options, initialValue}:{options:ReturnType<typeof usePriceOptions>; initialValue?:number}) {
  const id = useId()
  const [selected, setSelected] = useState<string>()
  const initial = initialValue !== undefined && options.values?.includes(initialValue) ? String(initialValue) : ''
  const candidate = selected ?? initial
  const value = candidate !== '' && options.values?.includes(Number(candidate)) ? candidate : ''
  const legacy = initialValue !== undefined && options.values && !options.values.includes(initialValue)
  return <div className="listing-price-field">
    <label htmlFor={id}>Valoare în mulțumescuri</label>
    <div className="listing-price-control">
    <select id={id} name="priceCredits" value={value} required disabled={!options.values}
      aria-describedby={id + '-hint'} onChange={event => setSelected(event.target.value)}>
      <option value="" disabled>Alege valoarea</option>
      {options.values?.map(price => <option key={price} value={price}>
        {price}
      </option>)}
    </select>
    <span className="listing-price-display" aria-hidden="true">
      {value || 'Alege valoarea'} <Heart size={15} fill="currentColor"/>
    </span>
    <ChevronDown size={15} aria-hidden="true"/>
    </div>
    <div id={id + '-hint'}>
      {value === '0' && <p>Gratuit</p>}
      {legacy && <p>Valoarea actuală este {initialValue} de mulțumescuri.
        Pentru a salva modificările, alege o valoare din listă.</p>}
      {!options.values && !options.error && <p role="status">Se încarcă valorile…</p>}
      {options.error && <p role="alert">Valorile nu au putut fi încărcate.{' '}
        <button type="button" className="quiet" onClick={options.reload}>Reîncearcă</button></p>}
    </div>
  </div>
}

const filterFields = [
  {name:'q', label:'Caută donații', maxLength:160},
  {name:'locality', label:'Localitate', maxLength:120},
]
const priceFilters = ['minPriceCredits', 'maxPriceCredits']

function Catalog({signedIn,addToCart}:{signedIn:boolean; addToCart:(item:Listing) => void}) {
  const prices = usePriceOptions()
  const [params,setParams] = useSearchParams()
  const page = Math.max(0, Number(params.get('page')) || 0)
  const sort = params.get('sort') === 'price' ? 'price' : 'recent'
  const query = new URLSearchParams({
    page: String(page), size: '12',
    sort: sort === 'price' ? 'priceCredits' : 'createdAt',
    direction: sort === 'price' ? 'ASC' : 'DESC',
  })
  const filters = new URLSearchParams()
  for (const name of [...filterFields.map(field => field.name), ...priceFilters, 'condition', 'category']) {
    const value = params.get(name)
    if (value) {
      filters.set(name, value)
      query.set(name, value)
    }
  }
  const catalogUrl = {pathname:'/', search:params.toString()}
  const {data,error} = useData<Page>('/api/v1/listings?' + query.toString())
  const {data:availability} = useData<ReservationAvailability[]>(availabilityUrl(data?.content.map(item => item.id)), Number(signedIn))

  function applyFilters(event:FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const next = new URLSearchParams({sort, page:'0'})
    form.forEach((value, name) => {
      const text = String(value).trim()
      if (text) next.set(name, text)
    })
    setParams(next)
  }

  function selectCategory(category:string) {
    const next = new URLSearchParams(params)
    if (category) next.set('category', category)
    else next.delete('category')
    next.set('page', '0')
    setParams(next)
  }

  function changePage(nextPage:number) {
    const next = new URLSearchParams(params)
    next.set('page', String(nextPage))
    setParams(next)
  }

  return <>
    <section className="hero">
      <div className="hero-copy">
        <span className="eyebrow"><Repeat2 size={18}/> MARKETPLACE-UL DE DONAȚII</span>
        <h1>Lucrurile bune<br/>merg mai departe.</h1>
        <p>Găsește ceva de care ai nevoie.<br/>Dă mai departe ce nu mai folosești.</p>
        <button type="button" className="button primary" onClick={() => document.getElementById('catalog')?.scrollIntoView({behavior:'smooth'})}>Explorează donații <ArrowDown size={17}/></button>
      </div>
      <div className="hero-art"><img src={brandReference} alt="Scaun din lemn lângă o fereastră"/></div>
    </section>
    <section id="catalog" className="catalog">
      <div className="category-bar" role="group" aria-label="Explorează după categorie">
        <button type="button" aria-pressed={!filters.has('category')} onClick={() => selectCategory('')}>
          <span className="category-icon category-all" aria-hidden="true"><LayoutGrid size={32}/></span>
          <span>Toate</span>
        </button>
        {categories.map((category, index) => <button key={category} type="button"
          aria-pressed={filters.get('category') === category} onClick={() => selectCategory(category)}>
          <span className="category-icon category-illustration" aria-hidden="true"
            style={{backgroundPosition:categoryIllustrationPositions[index]}}/>
          <span>{categoryLabels[category]}</span>
        </button>)}
      </div>
      <form className="catalog-filters" key={filters.toString()} onSubmit={applyFilters}>
        {filterFields.map(({name,label,maxLength}) => <label key={name}>{label}
          <input name={name} defaultValue={filters.get(name) ?? ''} maxLength={maxLength}/>
        </label>)}
        <fieldset className="value-filter">
          <legend>Valoare (mulțumescuri)</legend>
          <div>{(prices.values ?? []).map(value => <button key={value} type="button"
            aria-pressed={filters.get('minPriceCredits') === String(value) && filters.get('maxPriceCredits') === String(value)}
            onClick={event => {
              const form = event.currentTarget.form
              if (!form) return
              const next = new URLSearchParams({sort, page:'0'})
              new FormData(form).forEach((entry, name) => {
                const text = String(entry).trim()
                if (text && !priceFilters.includes(name)) next.set(name, text)
              })
              const selected = priceFilters.every(name => filters.get(name) === String(value))
              if (!selected) priceFilters.forEach(name => next.set(name, String(value)))
              setParams(next)
            }}>{value} <Heart size={15} fill="currentColor" aria-hidden="true"/></button>)}</div>
          {!prices.values && !prices.error && <p role="status">Se încarcă valorile…</p>}
          {prices.error && <p role="alert">Valorile nu au putut fi încărcate.{' '}
            <button type="button" className="quiet" onClick={prices.reload}>Reîncearcă</button></p>}
          <input type="hidden" name="minPriceCredits" value={filters.get('minPriceCredits') ?? ''}/>
          <input type="hidden" name="maxPriceCredits" value={filters.get('maxPriceCredits') ?? ''}/>
        </fieldset>
        <label>Categorie<CategorySelect value={filters.get('category') ?? ''} filter/></label>
        <label>Stare
          <select name="condition" defaultValue={filters.get('condition') ?? ''}
            onChange={event => event.currentTarget.form?.requestSubmit()}>
            <option value="">Orice stare</option>
            {Object.entries(conditions).map(([value,label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </label>
        <div className="filter-actions">
          <button className="button primary">Aplică filtre</button>
          <button type="button" className="quiet" onClick={event => { event.currentTarget.form?.reset(); setParams({sort,page:'0'}) }}>Șterge filtre</button>
        </div>
      </form>
      <div className="section-head"><div><h2>Explorează donațiile</h2>{data && <p>{data.totalElements} {data.totalElements === 1 ? 'anunț' : 'anunțuri'}</p>}</div>
        <label className="sort">Sortează după <select value={sort} onChange={e => setParams(previous => { const next = new URLSearchParams(previous); next.set('sort', e.target.value); next.set('page', '0'); return next })}><option value="recent">Cele mai recente</option><option value="price">Valoare crescătoare</option></select></label>
      </div>
      {error ? <p role="alert">{error}</p> : !data ? <p role="status">Se încarcă anunțurile…</p> : !data.content.length ? <p>Niciun anunț nu corespunde filtrelor.</p> :
        <div className="grid">{data.content.map(item => {
          const status = availability?.find(entry => entry.listingId === item.id)
          return <div className="favorite-card catalog-card" key={item.id}><Link className="card" state={{catalogUrl}} to={`/listing/${item.id}`}>
          <div className="card-photo"><Picture src={item.coverPhotoUrl} alt={item.title}/><span>{conditions[item.condition]}</span>
            {availability?.some(state => state.listingId === item.id && state.delivered) ?
              <span className="reservation-badge">Predat</span> :
              availability?.some(state => state.listingId === item.id && state.reserved) &&
                <span className="reservation-badge">Rezervat</span>}
          </div>
          <div className="card-copy"><div className="category">{categoryLabels[item.category] ?? item.category}</div><h3>{item.title}</h3><p><MapPin size={14}/>{item.locality}</p><strong>{item.priceCredits} <small>mulțumescuri</small></strong></div>
        </Link>
        {signedIn && status && !status.owned && !status.reserved && !status.delivered &&
          <Link className="button primary catalog-cart-action" to="/cart"
            aria-label={`Adaugă în coș: ${item.title}`} onClick={() => addToCart(item)}>Adaugă în coș</Link>}
        {signedIn && <FavoriteButton id={item.id}/>}</div>
        })}</div>}
      {data && (page > 0 || !data.last) && <nav className="pagination" aria-label="Paginile catalogului"><button disabled={!page} onClick={() => changePage(page-1)}><ArrowLeft size={16}/> Înapoi</button><button disabled={data.last} onClick={() => changePage(page+1)}>Înainte <ArrowRight size={16}/></button></nav>}
    </section>
  </>
}

const reservationUrl = '/api/v1/reservation-requests'
const notificationsUrl = '/api/v1/notifications'
const notificationActions = {
  PENDING:'a trimis o cerere de rezervare.',
  ACCEPTED:'a acceptat cererea ta de rezervare.',
  DECLINED:'a refuzat cererea ta de rezervare.',
  CANCELLED:'a anulat cererea de rezervare.',
  DELIVERED:'a confirmat primirea obiectului.',
}

type ReservationNotification = {
  id:string; requestId:string; title:string; event:keyof typeof notificationActions; createdAt:string; read:boolean
  actorName:string | null; actorIsOwner:boolean; automatic:boolean | null; purchasePrice:number | null
}

function notificationMessage(item:ReservationNotification) {
  if (item.event === 'DECLINED' && item.automatic === true) return 'A fost acceptată o altă cerere pentru acest obiect.'
  if (item.event === 'DECLINED' && item.automatic == null) return 'Cererea ta de rezervare a fost refuzată.'
  const actor = item.actorName || (item.actorIsOwner ? 'Proprietarul' : 'Solicitantul')
  if (item.purchasePrice != null) {
    if (item.event === 'ACCEPTED') return actor + ' a cumpărat obiectul pentru ' + item.purchasePrice + ' mulțumescuri. Stabiliți predarea.'
    if (item.event === 'DELIVERED') return actor + ' a confirmat primirea. Ai încasat ' + item.purchasePrice + ' mulțumescuri.'
    if (item.event === 'CANCELLED') return 'Achiziția a fost anulată. Cumpărătorului i-au fost restituite ' + item.purchasePrice + ' mulțumescuri.'
  }
  if (item.event === 'ACCEPTED' && !item.actorIsOwner) return `${actor} a cumpărat obiectul.`
  return `${actor} ${notificationActions[item.event]}`
}

function NotificationInbox({onRead}:{onRead:() => void}) {
  const [page,setPage] = useState(0)
  const [busy,setBusy] = useState(false)
  const [actionError,setActionError] = useState('')
  const navigate = useNavigate()
  const {data,error} = useData<{content:ReservationNotification[]; last:boolean}>(notificationsUrl + '?page=' + page)

  async function open(item:ReservationNotification) {
    setBusy(true)
    setActionError('')
    try {
      if (!item.read) {
        await write(notificationsUrl + '/' + item.id + '/read', undefined, {}, 'PUT')
        onRead()
      }
      navigate('/transactions/' + item.requestId)
    } catch (failure) {
      setActionError((failure as Error).message)
    } finally {
      setBusy(false)
    }
  }

  return <section className="owned-listings">
    <h1>Notificări</h1>
    {(error || actionError) && <p role="alert">{error || actionError}</p>}
    {!data && !error && <p role="status">Se încarcă notificările…</p>}
    {data?.content.length === 0 && <p>Nu ai notificări pe această pagină.</p>}
    {!!data?.content.length && <ol className="notification-list">
      {data.content.map(item => <li className={'notification-row' + (item.read ? '' : ' notification-row-unread')} key={item.id}>
        <div className={'notification-state-icon' + (item.read ? ' notification-state-read' : '')} aria-hidden="true">
          {item.read ? <Check size={16}/> : <Bell size={16}/>}
        </div>
        <div className="notification-copy">
          <h2>{item.title}</h2>
          <p>{notificationMessage(item)}</p>
        </div>
        <div className="notification-row-meta">
          <time dateTime={item.createdAt}>
            {new Date(item.createdAt).toLocaleString('ro-RO', {day:'2-digit',month:'2-digit',year:'numeric',hour:'2-digit',minute:'2-digit'})}
          </time>
          <span className={item.read ? 'notification-status-read' : 'notification-status-unread'}>
            {item.read ? 'Citită' : 'Necitită'}
          </span>
          <button className="transaction-details-link" disabled={busy} onClick={() => open(item)}>
            Vezi tranzacția <ArrowRight size={16} aria-hidden="true"/>
          </button>
        </div>
      </li>)}
    </ol>}
    {(page > 0 || data && !data.last) && <div className="owned-actions">
      <button className="quiet" disabled={page === 0 || busy} onClick={() => setPage(page - 1)}>Pagina anterioară</button>
      <button className="quiet" disabled={!data || data.last || busy} onClick={() => setPage(page + 1)}>Pagina următoare</button>
    </div>}
  </section>
}
type ReservationAvailability = {listingId:string; reserved:boolean; owned:boolean; pending:boolean; delivered:boolean; sold:boolean}

function availabilityUrl(ids?:string[]) {
  return ids?.length ? reservationUrl + '/availability?listingIds=' + ids.join(',') : undefined
}
const reservationLabels = {
  PENDING:'În așteptare', ACCEPTED:'Acceptată', DECLINED:'Refuzată', CANCELLED:'Anulată', DELIVERED:'Obiect predat',
}
type ReservationStatus = keyof typeof reservationLabels
type Reservation = {id:string; listingId:string; title:string; status:ReservationStatus; received:boolean;
  purchasePrice:number | null; createdAt:string; participantId:string; participantName:string | null; conversationId:string | null}

function transactionLabel(item:Reservation) {
  if (item.purchasePrice == null) return (item.received ? 'Cerere de rezervare primită' : 'Cerere de rezervare trimisă') + ' · ' + reservationLabels[item.status]
  const labels:Record<ReservationStatus,string> = {
    PENDING:'În așteptare', ACCEPTED:'Achiziționat — de predat', DELIVERED:'Predare confirmată',
    CANCELLED:'Achiziție anulată', DECLINED:'Achiziție refuzată',
  }
  return labels[item.status]
}

function transactionConfirmation(item:Reservation, status:ReservationStatus) {
  if (status === 'DELIVERED') return item.purchasePrice != null
    ? 'Confirmi că ai primit obiectul? Vânzătorul va primi ' + item.purchasePrice + ' mulțumescuri.'
    : 'Confirmi că ai primit obiectul?'
  if (status === 'CANCELLED') return item.purchasePrice != null
    ? 'Anulezi achiziția? Cumpărătorul va primi înapoi ' + item.purchasePrice + ' mulțumescuri.'
    : 'Anulezi cererea de rezervare?'
  return undefined
}

function TransactionDetail() {
  const {id} = useParams()
  const [revision,refresh] = useState(0)
  const [busy,setBusy] = useState(false)
  const [actionError,setActionError] = useState('')
  const {data:item,error} = useData<Reservation>(reservationUrl + '/' + id, revision)
  async function change(status:ReservationStatus) {
    if (!item) return
    const confirmation = transactionConfirmation(item,status)
    if (confirmation && !window.confirm(confirmation)) return
    setBusy(true)
    setActionError('')
    try {
      await write(reservationUrl + '/' + item.id, JSON.stringify({status}), {'Content-Type':'application/json'}, 'PATCH')
      refresh(value => value + 1)
    } catch (failure) {
      setActionError((failure as Error).message)
    } finally { setBusy(false) }
  }
  return <section className="transaction-detail">
    <Link className="transaction-details-link" to="/requests"><ArrowLeft size={16} aria-hidden="true"/> Înapoi la tranzacții și rezervări</Link>
    <h1>{item?.purchasePrice === null ? 'Detaliile rezervării' : 'Detaliile tranzacției'}</h1>
    {(error || actionError) && <p role="alert">{error || actionError}</p>}
    {!item && !error && <p role="status">Se încarcă detaliile…</p>}
    {item && <article className="transaction-card transaction-detail-card">
      <div className="transaction-detail-header">
        <div className="transaction-detail-object">
          <div className="transaction-detail-photo">
            <Picture src={'/api/v1/listings/' + item.listingId + '/photos/cover'} alt={item.title}/>
          </div>
          <div className="transaction-detail-copy">
            <h2>{item.title}</h2>
            <p className="transaction-detail-state">{item.purchasePrice == null ? reservationLabels[item.status] : transactionLabel(item)}</p>
            <Link className="transaction-details-link" to={'/listing/' + item.listingId}>
              Vezi anunțul <ArrowRight size={16} aria-hidden="true"/>
            </Link>
          </div>
        </div>
        {item.purchasePrice != null && <div className="transaction-detail-price">
          <span>Valoarea achiziției</span>
          <p><strong>{item.purchasePrice.toLocaleString('ro-RO')}</strong><span>mulțumescuri</span></p>
        </div>}
      </div>
      <dl className="transaction-detail-meta">
        <div><dt>{item.received ? 'Cumpărător' : 'Vânzător'}</dt><dd>{item.participantName || 'Utilizator Multumescu'}</dd></div>
        <div><dt>Creată la</dt><dd><time dateTime={item.createdAt}>
          {new Date(item.createdAt).toLocaleString('ro-RO', {day:'2-digit',month:'2-digit',year:'numeric',hour:'2-digit',minute:'2-digit'})}
        </time></dd></div>
      </dl>
      {item.purchasePrice != null && item.status === 'ACCEPTED' &&
        <p className="transaction-detail-note">{item.received ? 'Mulțumescurile vor fi încasate după ce cumpărătorul confirmă primirea obiectului.'
          : 'Mulțumescurile au fost debitate. Confirmă primirea după ce ai primit obiectul.'}</p>}
      {item.purchasePrice != null && item.status === 'CANCELLED' && <p className="transaction-detail-note">Suma a fost restituită cumpărătorului.</p>}
      {item.purchasePrice != null && item.status === 'DELIVERED' && <p className="transaction-detail-note">Suma a fost încasată de vânzător.</p>}
      <div className="transaction-detail-footer">
        <nav className="transaction-detail-links" aria-label="Legături pentru tranzacție">
          {item.conversationId ? <Link className="transaction-details-link" to={'/messages/' + item.conversationId}>
            <MessageCircle size={16} aria-hidden="true"/> Deschide conversația
          </Link> : !item.received && <Link className="transaction-details-link" to={'/messages/listing/' + item.listingId}>
            <MessageCircle size={16} aria-hidden="true"/> Scrie vânzătorului
          </Link>}
          <Link className="transaction-details-link" to="/wallet"><WalletIcon size={16} aria-hidden="true"/> Vezi portofelul</Link>
        </nav>
        {(item.status === 'ACCEPTED' || item.status === 'PENDING') && <div className="owned-actions">
          {item.received && item.status === 'PENDING' && <>
            <button className="button primary" disabled={busy} onClick={() => change('ACCEPTED')}>Acceptă</button>
            <button className="button transaction-secondary" disabled={busy} onClick={() => change('DECLINED')}>Refuză</button>
          </>}
          {!item.received && item.status === 'ACCEPTED' &&
            <button className="button primary" disabled={busy} onClick={() => change('DELIVERED')}>Confirmă primirea</button>}
          {(item.status === 'ACCEPTED' || (!item.received && item.status === 'PENDING')) &&
            <button className="button transaction-secondary" disabled={busy} onClick={() => change('CANCELLED')}>Anulează</button>}
        </div>}
      </div>
    </article>}
  </section>
}
function CartCreditValue({value,variant = 'item'}:{
  value:number | bigint; variant?:'item' | 'balance' | 'total' | 'notice'
}) {
  return <span className={'cart-credit-value cart-credit-' + variant}>
    <strong className="cart-credit-number">{value.toLocaleString('ro-RO')}</strong>
    <span className="cart-credit-unit">mulțumescuri</span>
  </span>
}

function Cart({items,remove,clear,replace}:{items:Listing[]; remove:(id:string) => void; clear:() => void; replace:(item:Listing) => void}) {
  const navigate = useNavigate()
  const [walletRevision,refreshWallet] = useState(0)
  const {data:wallet,error} = useData<{balance:string}>('/api/v1/wallet', walletRevision)
  const [issues,setIssues] = useState<{id:string; title:string; updated?:Listing}[]>([])
  const [busy,setBusy] = useState(false)
  const [actionError,setActionError] = useState('')
  const total = items.reduce((sum,item) => sum + BigInt(item.priceCredits), 0n)
  const balance = wallet ? BigInt(wallet.balance) : undefined

  async function validateCart() {
      const availability = await request<ReservationAvailability[]>(availabilityUrl(items.map(item => item.id))!)
      const current = await Promise.all(items.map(async item => {
        const state = availability.find(value => value.listingId === item.id)
        if (!state || state.reserved || state.delivered || state.owned) return {id:item.id,title:item.title}
        let latest:Listing
        try {
          latest = await request<Listing>('/api/v1/listings/' + item.id)
        } catch (failure) {
          if ((failure as {status?:number}).status === 404) return {id:item.id,title:item.title}
          throw failure
        }
        return latest.priceCredits === item.priceCredits ? undefined : {id:item.id,title:item.title,updated:latest}
      }))
      const changes = current.filter(item => item !== undefined)
      setIssues(changes)
      return changes.length === 0
  }

  async function refreshCart() {
    setBusy(true)
    setActionError('')
    try {
      await validateCart()
    } catch (failure) {
      setActionError((failure as Error).message)
    } finally {
      refreshWallet(value => value + 1)
      setBusy(false)
    }
  }

  async function checkout() {
    setBusy(true)
    setActionError('')
    try {
      if (!(await validateCart())) return
      const prices = Object.fromEntries(items.map(item => [item.id,item.priceCredits]))
      await write(reservationUrl + '/checkout', JSON.stringify({items:prices}), {'Content-Type':'application/json'})
      clear()
      navigate('/requests')
    } catch (failure) {
      setActionError((failure as Error).message)
    } finally {
      refreshWallet(value => value + 1)
      setBusy(false)
    }
  }

  return <section className="cart-page">
    <h1>Coșul meu</h1>
    {issues.filter(issue => items.some(item => item.id === issue.id)).map(issue => <article className="owned-listing" key={issue.id} role="alert">
      <h2>{issue.title}</h2>
      <p>{issue.updated ? <>Valoarea s-a schimbat la <CartCreditValue value={issue.updated.priceCredits} variant="notice"/>.</> : 'Obiectul nu mai este disponibil.'}</p>
      {issue.updated && <button disabled={busy} onClick={() => {
        replace(issue.updated!)
        setIssues(current => current.filter(item => item.id !== issue.id))
      }}>Acceptă valoarea nouă</button>}
      <button disabled={busy} onClick={() => {
        remove(issue.id)
        setIssues(current => current.filter(item => item.id !== issue.id))
      }}>Scoate din coș</button>
    </article>)}
    {items.length === 0 ? <div className="cart-summary">
      <p>Coșul este gol.</p>
      <Link className="button primary" to="/">Explorează donațiile</Link>
    </div> : <div className="cart-layout">
      <section className="cart-items">
        <h2>{items.length} {items.length === 1 ? 'obiect' : 'obiecte'}</h2>
        {items.map(item => <article className="cart-item" key={item.id}>
          <div className="cart-item-photo"><Picture src={item.coverPhotoUrl} alt={item.title}/></div>
          <div className="cart-item-copy">
            <h3><Link to={'/listing/' + item.id}>{item.title}</Link></h3>
            <p className="cart-item-price"><CartCreditValue value={item.priceCredits}/></p>
            <p>{item.locality}</p>
            <button className="cart-remove" disabled={busy} onClick={() => remove(item.id)}>Scoate din coș</button>
          </div>
        </article>)}
      </section>
      <aside className="cart-summary">
      <h2>Sumar</h2>
      <button className="cart-refresh" disabled={busy || items.length > 100} onClick={refreshCart}><RotateCw size={16} aria-hidden="true"/> Verifică produsele</button>
      <dl>
        {balance !== undefined && <div><dt>Sold disponibil</dt><dd><CartCreditValue value={balance} variant="balance"/></dd></div>}
        <div className="cart-total"><dt>Total</dt><dd><CartCreditValue value={total} variant="total"/></dd></div>
      </dl>
      {balance === undefined && !error && <p role="status">Se încarcă soldul…</p>}
      {balance !== undefined && balance < total &&
        <p className="cart-shortfall">Îți lipsesc <CartCreditValue value={total - balance} variant="notice"/>.</p>}
      {items.length > 100 && <p>Poți confirma cel mult 100 de obiecte odată.</p>}
      <button className="button primary" disabled={busy || balance === undefined || balance < total || items.length > 100}
        onClick={checkout}>{busy ? 'Se confirmă…' : 'Confirmă achiziția'}</button>
      {(error || actionError) && <p role="alert">{error || actionError}</p>}
      </aside>
    </div>}
  </section>
}

const chatUrl = '/api/v1/chat'
type ChatPage<T> = {items:T[]; more:boolean}
type ChatConversation = {id:string; listingId:string; title:string; participant:string | null; unread:boolean; priceCredits:number; lastMessage:string | null; lastMessageAt:string | null; listingStatus:string}
type ChatMessage = {id:number; mine:boolean; body:string; createdAt:string}


type ChatConnection = 'connecting' | 'connected' | 'reconnecting' | 'offline'
function chatActivityTime(value:string) {
  const date = new Date(value)
  return date.toDateString() === new Date().toDateString()
    ? date.toLocaleTimeString('ro-RO', {hour:'2-digit',minute:'2-digit'})
    : date.toLocaleDateString('ro-RO', {day:'2-digit',month:'2-digit'})
}

const chatListingLabels:Record<string,string> = {
  AVAILABLE:'Disponibil', RESERVED:'Rezervat', DELIVERED:'Predat', UNAVAILABLE:'Anunț indisponibil',
}

function ChatConnectionNotice({connection}:{connection:ChatConnection}) {
  if (connection !== 'reconnecting' && connection !== 'offline') return null
  return <p className="messenger-connection" role="status">
    {connection === 'offline' ? 'Ești offline. Mesajele se vor actualiza după reconectare.' : 'Se reface conexiunea la mesaje…'}
  </p>
}

function ConversationList({revision,activeId}:{revision:number; activeId?:string}) {
  const [page,setPage] = useState(0)
  const {data,error} = useData<ChatPage<ChatConversation>>(chatUrl + '?page=' + page, revision)
  const [saved,setSaved] = useState<{page:number; data:ChatPage<ChatConversation>}>()
  useEffect(() => { if (data) setSaved({page,data}) }, [data,page])
  const current = data ?? (saved?.page === page ? saved.data : undefined)
  return <aside className="messenger-sidebar">
    <h2>Conversații</h2>
    {error && <p role="alert">{error}</p>}
    {!current && !error && <p role="status">Se încarcă mesajele…</p>}
    {current?.items.length === 0 && <p className="messenger-empty">Nu ai conversații pe această pagină.</p>}
    <nav aria-label="Conversații">{current?.items.map(item =>
      <Link className={'conversation-row' + (item.unread ? ' conversation-unread' : '')}
        aria-current={activeId === item.id ? 'page' : undefined} to={'/messages/' + item.id} key={item.id}>
        <div className="conversation-photo">
          {item.listingStatus === 'UNAVAILABLE' ? <ImageIcon aria-hidden="true"/> :
            <Picture src={'/api/v1/listings/' + item.listingId + '/photos/cover'} alt=""/>}
        </div>
        <div className="conversation-copy">
          <div className="conversation-heading">
            <strong>{item.participant?.trim() || 'Utilizator Multumescu'}</strong>
            {item.lastMessageAt && <time dateTime={item.lastMessageAt}>
              {chatActivityTime(item.lastMessageAt)}
            </time>}
          </div>
          <span className="conversation-listing">{item.title}</span>
          <span className="conversation-preview">{item.lastMessage || 'Deschide conversația'}</span>
        </div>
        {item.unread && <span className="conversation-unread-dot" role="img" aria-label="Mesaje necitite"/>}
      </Link>)}</nav>
    {(page > 0 || current?.more) && <nav className="pagination" aria-label="Paginile conversațiilor">
      <button disabled={page === 0} onClick={() => setPage(page - 1)}>Înapoi</button>
      <button disabled={!current?.more} onClick={() => setPage(page + 1)}>Înainte</button>
    </nav>}
  </aside>
}

function ChatInbox({revision,connection}:{revision:number; connection:ChatConnection}) {
  return <section className="messenger-page">
    <h1>Mesaje</h1>
    <ChatConnectionNotice connection={connection}/>
    <div className="messenger messenger-inbox-page">
      <ConversationList revision={revision}/>
      <div className="messenger-select"><MessageCircle size={32} aria-hidden="true"/><p>Alege o conversație pentru a citi mesajele.</p></div>
    </div>
  </section>
}

function ChatThread({revision,onRead,connection}:{revision:number; onRead:() => void; connection:ChatConnection}) {
  const shell = useRef<HTMLDivElement>(null)
  useEffect(() => {
    const root = shell.current
    const viewport = window.visualViewport
    if (!root || !viewport) return
    const initialHeight = viewport.height
    const resize = () => {
      if (window.innerWidth > 700) {
        root.style.removeProperty('height')
        root.classList.remove('messenger-keyboard')
        return
      }
      const available = viewport.height + viewport.offsetTop - Math.max(root.getBoundingClientRect().top, viewport.offsetTop) - 12
      root.style.height = Math.max(240, available) + 'px'
      root.classList.toggle('messenger-keyboard', viewport.height < initialHeight * 0.75)
    }
    resize()
    viewport.addEventListener('resize', resize)
    viewport.addEventListener('scroll', resize)
    window.addEventListener('resize', resize)
    return () => {
      viewport.removeEventListener('resize', resize)
      viewport.removeEventListener('scroll', resize)
      window.removeEventListener('resize', resize)
    }
  }, [])
  const {listingId,conversationId} = useParams()
  const navigate = useNavigate()
  const url = conversationId ? chatUrl + '/' + conversationId : chatUrl + '/listing/' + listingId
  const {data,error} = useData<ChatConversation | null>(url,revision)
  const [saved,setSaved] = useState<{url:string; value:ChatConversation | null}>()
  useEffect(() => { if (data !== undefined) setSaved({url,value:data}) }, [data,url])
  const conversation = data !== undefined ? data : saved?.url === url ? saved.value : undefined
  const {data:listing} = useData<Listing>(listingId ? '/api/v1/listings/' + listingId : undefined)
  const id = conversationId ?? conversation?.id
  const objectId = conversation?.listingId ?? listingId
  const unavailable = conversation?.listingStatus === 'UNAVAILABLE'
  return <section className="messenger-page">
    <div className="messenger messenger-thread" ref={shell}>
      <ConversationList revision={revision} activeId={id}/>
      <div className="messenger-conversation">
        <header className="messenger-thread-heading">
          <Link className="transaction-details-link" to="/messages"><ArrowLeft size={16} aria-hidden="true"/> Mesaje</Link>
          <h1>{conversation?.participant?.trim() || (conversation ? 'Conversație' : 'Conversație cu proprietarul')}</h1>
        </header>
        <ChatConnectionNotice connection={connection}/>
        {objectId && <div className="messenger-listing">
          <div className="messenger-listing-photo">
            {unavailable ? <ImageIcon aria-label="Fotografie indisponibilă"/> :
              <Picture src={'/api/v1/listings/' + objectId + '/photos/cover'} alt=""/>}
          </div>
          <div>
            <h2>{conversation?.title ?? listing?.title ?? 'Anunț'}</h2>
            {(conversation || listing) && <p><strong>{(conversation?.priceCredits ?? listing?.priceCredits ?? 0).toLocaleString('ro-RO')}</strong> mulțumescuri</p>}
            <p className="messenger-listing-state">{chatListingLabels[conversation?.listingStatus ?? 'AVAILABLE']}</p>
          </div>
          {!unavailable && <Link className="transaction-details-link" to={'/listing/' + objectId}>Vezi anunțul <ArrowUpRight size={16} aria-hidden="true"/></Link>}
        </div>}
        {error && <p className="messenger-error" role="alert">{error}</p>}
        {conversation !== undefined && <ChatComposer key={url} id={id} revision={revision} onRead={onRead}
          participant={conversation?.participant?.trim() || 'Interlocutor'} sendUrl={id ? chatUrl + '/' + id + '/messages' : url}
          onSent={newId => { if (!id) navigate('/messages/' + newId, {replace:true}) }}/>}
      </div>
    </div>
  </section>
}

function ChatComposer({id,revision,sendUrl,onRead,onSent,participant}:{
  id?:string; revision:number; sendUrl:string; onRead:() => void; onSent:(id:string) => void; participant:string
}) {
  const [localRevision,refresh] = useState(0)
  const [older,setOlder] = useState<ChatPage<ChatMessage>>({items:[],more:true})
  const [body,setBody] = useState('')
  const [busy,setBusy] = useState(false)
  const [loadingOlder,setLoadingOlder] = useState(false)
  const [actionError,setActionError] = useState('')
  const [newMessages,setNewMessages] = useState(false)
  const {data,error} = useData<ChatPage<ChatMessage>>(id ? chatUrl + '/' + id + '/messages' : undefined, revision + localRevision)
  const [latest,setLatest] = useState<ChatPage<ChatMessage>>()
  useEffect(() => {
    if (!data) return
    setLatest(previous => ({
      items:Array.from(new Map([...(previous?.items ?? []),...data.items].map(item => [item.id,item])).values())
        .sort((first,second) => second.id - first.id),
      more:data.more,
    }))
  }, [data])
  const scrollBox = useRef<HTMLDivElement>(null)
  const following = useRef(true)
  const previousNewest = useRef<number | undefined>(undefined)
  const prepend = useRef<{height:number; top:number} | undefined>(undefined)
  const acknowledged = useRef(0)
  const readCallback = useRef(onRead)
  readCallback.current = onRead
  const displayed = useMemo(() => Array.from(new Map([...older.items,...(latest?.items ?? [])]
    .map(item => [item.id,item])).values()).sort((first,second) => first.id - second.id), [older.items,latest])
  const newest = latest?.items[0]?.id

  useLayoutEffect(() => {
    const root = scrollBox.current
    if (!root) return
    if (prepend.current) {
      root.scrollTop = prepend.current.top + root.scrollHeight - prepend.current.height
      prepend.current = undefined
    } else if (following.current) {
      root.scrollTop = root.scrollHeight
      setNewMessages(false)
    } else if (newest !== previousNewest.current && previousNewest.current !== undefined) {
      setNewMessages(true)
    }
    previousNewest.current = newest
  }, [displayed,newest])

  useEffect(() => {
    const root = scrollBox.current
    if (!root || !id) return
    const acknowledgeVisible = () => {
      if (document.visibilityState !== 'visible') return
      const bounds = root.getBoundingClientRect()
      const viewportTop = window.visualViewport?.offsetTop ?? 0
      const viewportBottom = viewportTop + (window.visualViewport?.height ?? window.innerHeight)
      const top = Math.max(bounds.top,viewportTop)
      const bottom = Math.min(bounds.bottom,viewportBottom)
      const visible = Array.from(root.querySelectorAll<HTMLElement>('[data-incoming-id]')).filter(node => {
        const rectangle = node.getBoundingClientRect()
        return rectangle.bottom > top && rectangle.top < bottom
      })
      const last = Math.max(acknowledged.current,...visible.map(node => Number(node.dataset.incomingId)))
      if (last <= acknowledged.current) return
      const previous = acknowledged.current
      acknowledged.current = last
      write(chatUrl + '/' + id + '/read', JSON.stringify({messageId:last}), {'Content-Type':'application/json'}, 'PUT')
        .then(() => readCallback.current(), () => {
          if (acknowledged.current === last) acknowledged.current = previous
        })
    }
    const observer = new IntersectionObserver(acknowledgeVisible, {root,threshold:0.01})
    root.querySelectorAll('[data-incoming-id]').forEach(node => observer.observe(node))
    document.addEventListener('visibilitychange',acknowledgeVisible)
    root.addEventListener('scroll',acknowledgeVisible)
    acknowledgeVisible()
    return () => {
      observer.disconnect()
      document.removeEventListener('visibilitychange',acknowledgeVisible)
      root.removeEventListener('scroll',acknowledgeVisible)
    }
  }, [id,displayed])

  async function loadOlder() {
    const before = older.items.at(-1)?.id ?? latest?.items.at(-1)?.id
    if (!before) return
    setLoadingOlder(true)
    setActionError('')
    try {
      const page = await request<ChatPage<ChatMessage>>(chatUrl + '/' + id + '/messages?before=' + before)
      const root = scrollBox.current
      if (root) prepend.current = {height:root.scrollHeight,top:root.scrollTop}
      setOlder(previous => ({items:[...previous.items,...page.items],more:page.more}))
    } catch (failure) {
      setActionError((failure as Error).message)
    } finally { setLoadingOlder(false) }
  }

  async function send(event:FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (busy || !body.trim()) return
    setBusy(true)
    setActionError('')
    try {
      const result = await write<{conversationId:string}>(sendUrl, JSON.stringify({body:body.trim()}), {'Content-Type':'application/json'})
      setBody('')
      following.current = true
      refresh(value => value + 1)
      onSent(result.conversationId)
    } catch (failure) {
      setActionError((failure as Error).message)
    } finally { setBusy(false) }
  }

  return <div className="messenger-body">
    <div className="messenger-history" ref={scrollBox} onScroll={event => {
      const root = event.currentTarget
      following.current = root.scrollHeight - root.scrollTop - root.clientHeight < 48
      if (following.current) setNewMessages(false)
    }} tabIndex={0} aria-label="Istoricul conversației">
      {(older.items.length ? older.more : latest?.more) &&
        <button className="messenger-older" disabled={loadingOlder} onClick={loadOlder}>Încarcă mesaje mai vechi</button>}
      {!displayed.length && !error && <p className="messenger-empty">{id ? 'Se încarcă mesajele…' : 'Trimite primul mesaj despre acest obiect.'}</p>}
      <ol className="chat-messages" aria-label="Mesaje">
        {displayed.map((item,index) => <Fragment key={item.id}>
          {(index === 0 || new Date(displayed[index-1].createdAt).toDateString() !== new Date(item.createdAt).toDateString()) &&
            <li className="chat-date-separator">{new Date(item.createdAt).toLocaleDateString('ro-RO', {day:'numeric',month:'long',year:'numeric'})}</li>}
          <li className={item.mine ? 'chat-mine' : undefined} data-incoming-id={!item.mine ? item.id : undefined}>
            <span className="chat-sender">{item.mine ? 'Tu' : participant}</span>
            <p>{item.body}</p>
            <time dateTime={item.createdAt}>{new Date(item.createdAt).toLocaleTimeString('ro-RO', {hour:'2-digit',minute:'2-digit'})}</time>
          </li>
        </Fragment>)}
      </ol>
    </div>
    {newMessages && <button className="messenger-new" onClick={() => {
      const root = scrollBox.current
      if (root) root.scrollTop = root.scrollHeight
      following.current = true
      setNewMessages(false)
    }}>Mesaje noi <ArrowDown size={14} aria-hidden="true"/></button>}
    {(error || actionError) && <p className="messenger-error" role="alert">{error || actionError}</p>}
    <form className="chat-compose" onSubmit={send}>
      <label htmlFor="chat-message">Mesaj</label>
      <div><textarea id="chat-message" rows={2} required maxLength={2000} placeholder="Scrie un mesaj…"
        value={body} onChange={event => setBody(event.target.value)}/>
      <button className="button primary" disabled={busy || !body.trim()}>{busy ? 'Se trimite…' : 'Trimite'}</button></div>
    </form>
  </div>
}

type CreditRules = {publicationEnabled:boolean; publicationAmount:number; welcomeEnabled:boolean; welcomeAmount:number; profileEnabled:boolean; profileAmount:number}
type CreditRuleChange = {actorId:string; changedAt:string; previousRules:string; newRules:string}
const creditRulesUrl = '/api/v1/admin/credit-rules'


const bonusDefinitions = [
  {key:'publication', title:'Publicare anunț', icon:Plus,
    description:'Se acordă la publicarea fiecărui anunț nou.'},
  {key:'welcome', title:'Bun venit', icon:UserRound,
    description:'Se acordă la crearea unui cont nou.'},
  {key:'profile', title:'Profil complet', icon:Check,
    description:'O singură dată, după completarea profilului, inclusiv telefon și adresă.'},
] as const

type BonusKey = typeof bonusDefinitions[number]['key']
type CreditRulesDraft = {[K in keyof CreditRules]: K extends `${string}Amount` ? string : boolean}
function creditRulesDraft(rules:CreditRules):CreditRulesDraft {
  return {...rules, publicationAmount:String(rules.publicationAmount), welcomeAmount:String(rules.welcomeAmount),
    profileAmount:String(rules.profileAmount)}
}

function validCreditRuleAmount(value:string) {
  return value.trim() !== '' && Number.isSafeInteger(Number(value)) && Number(value) >= 0 && Number(value) <= 2147483647
}

function CreditRulesAdmin() {
  const [revision,refresh] = useState(0)
  const [historyRevision,refreshHistory] = useState(0)
  const [busy,setBusy] = useState(false)
  const [status,setStatus] = useState('')
  const [saveError,setSaveError] = useState('')
  const [baseline,setBaseline] = useState<CreditRules>()
  const [draft,setDraft] = useState<CreditRulesDraft>()
  const [historyRows,setHistoryRows] = useState<CreditRuleChange[]>()
  const {data,error} = useData<CreditRules>(creditRulesUrl, revision)
  const {data:history,error:historyError} = useData<CreditRuleChange[]>(creditRulesUrl + '/history', historyRevision)
  useEffect(() => {
    if (data) {setBaseline(data);setDraft(creditRulesDraft(data))}
  }, [data])
  useEffect(() => {if (history) setHistoryRows(history)}, [history])
  const valid = !!draft && bonusDefinitions.every(({key}) => validCreditRuleAmount(draft[`${key}Amount`]))
  const dirty = !!draft && !!baseline && bonusDefinitions.some(({key}) =>
    draft[`${key}Enabled`] !== baseline[`${key}Enabled`] || draft[`${key}Amount`] !== String(baseline[`${key}Amount`]))
  function change<K extends keyof CreditRulesDraft>(key:K, value:CreditRulesDraft[K]) {
    setDraft(current => current ? {...current,[key]:value} : current)
    setStatus('')
    setSaveError('')
  }
  return <section className="admin-rules">
    <div className="admin-heading">
      <p className="admin-kicker"><ClipboardList size={16} aria-hidden="true"/> Administrare</p>
      <h1>Bonusuri și recompense</h1>
      <p>Configurează mulțumescurile acordate comunității.</p>
    </div>
    <p className="admin-notice">Modificările se aplică acordărilor viitoare. Soldurile și bonusurile deja acordate rămân neschimbate.</p>
    {error && <p role="alert">{error} <button className="quiet" onClick={() => refresh(value => value + 1)}>Reîncearcă</button></p>}
    {!draft && !error && <p role="status">Se încarcă regulile…</p>}
    {draft && baseline && <form className="admin-rules-form" aria-busy={busy} onSubmit={async event => {
      event.preventDefault()
      if (!valid || !dirty || busy) return
      setBusy(true);setStatus('');setSaveError('')
      try {
        const saved = await write<CreditRules>(creditRulesUrl, JSON.stringify({
          publicationEnabled:draft.publicationEnabled, publicationAmount:Number(draft.publicationAmount),
          welcomeEnabled:draft.welcomeEnabled, welcomeAmount:Number(draft.welcomeAmount),
          profileEnabled:draft.profileEnabled, profileAmount:Number(draft.profileAmount),
        }), {'Content-Type':'application/json'}, 'PUT')
        setBaseline(saved)
        setDraft(creditRulesDraft(saved))
        setStatus('Regulile au fost salvate.')
        refreshHistory(value => value + 1)
      } catch (failure) {setSaveError((failure as Error).message)}
      finally {setBusy(false)}
    }}>
      <div className="bonus-grid">
        {bonusDefinitions.map(bonus => {
          const enabledKey = `${bonus.key}Enabled` as const
          const amountKey = `${bonus.key}Amount` as const
          const enabled = draft[enabledKey]
          const amountValid = validCreditRuleAmount(draft[amountKey])
          const Icon = bonus.icon
          const inputId = 'bonus-' + bonus.key
          return <article key={bonus.key} className={'bonus-card' + (enabled ? ' bonus-card-active' : '')}>
            <fieldset disabled={busy}>
              <legend><span className="bonus-icon"><Icon size={20} aria-hidden="true"/></span>{bonus.title}</legend>
              <p className="bonus-description">{bonus.description}</p>
              <label className="bonus-toggle"><input type="checkbox" name={enabledKey}
                checked={enabled} onChange={event => change(enabledKey,event.target.checked)}/>
                <span>{enabled ? 'Activ' : 'Inactiv'}</span>
              </label>
              <div className="bonus-value">
                <label htmlFor={inputId}>Valoarea bonusului</label>
                <div className="bonus-amount-control">
                  <input id={inputId} name={amountKey} type="number" min="0" max="2147483647" step="1"
                    required value={draft[amountKey]} aria-invalid={!amountValid} aria-describedby={inputId + '-hint'}
                    onChange={event => change(amountKey,event.target.value)}/>
                  <Heart size={17} fill="currentColor" aria-hidden="true"/><span>mulțumescuri</span>
                </div>
              </div>
              <p id={inputId + '-hint'} className="bonus-hint">{!amountValid ? 'Introdu un număr întreg între 0 și 2.147.483.647.' : !enabled ?
                'Bonusul nu se acordă cât timp regula este inactivă.' :
                Number(draft[amountKey]) === 0 ? 'Valoarea 0 nu acordă mulțumescuri.' : 'Se aplică acordărilor viitoare.'}</p>
            </fieldset>
          </article>
        })}
      </div>
      <div className="admin-savebar">
        <p>{busy ? 'Se salvează…' : dirty ? 'Ai modificări nesalvate.' : 'Nu există modificări nesalvate.'}</p>
        <div>
          <button className="button admin-reset" type="button" disabled={busy || !dirty}
            onClick={() => {setDraft(creditRulesDraft(baseline));setStatus('');setSaveError('')}}>Renunță la modificări</button>
          <button className="button primary" disabled={busy || !valid || !dirty}>
            {busy ? 'Se salvează…' : 'Salvează regulile'}
          </button>
        </div>
      </div>
      {saveError && <p className="admin-feedback admin-error" role="alert">{saveError}</p>}
    </form>}
    {status && <p className="admin-feedback admin-success" role="status"><Check size={17} aria-hidden="true"/>{status}</p>}
    <section className="admin-history" aria-labelledby="admin-history-title">
      <div className="admin-history-heading"><div><h2 id="admin-history-title">Istoricul modificărilor</h2>
        <p>Ultimele 50 de modificări înregistrate.</p></div>
        <button className="button admin-reset" type="button" onClick={() => refreshHistory(value => value + 1)}>
          <RotateCw size={16} aria-hidden="true"/> Actualizează istoricul
        </button>
      </div>
      {historyError && <p role="alert">Istoricul nu a putut fi actualizat. {historyError}</p>}
      {!history && !historyError && <p role="status">{historyRows ? 'Se actualizează istoricul…' : 'Se încarcă istoricul…'}</p>}
      {historyRows?.length === 0 && <p className="admin-history-empty">Nu există modificări înregistrate.</p>}
      {!!historyRows?.length && <div className="admin-history-panel"><table className="admin-history-table">
        <caption className="sr-only">Modificările regulilor de bonus</caption>
        <thead><tr><th scope="col">Dată</th><th scope="col">Modificări</th><th scope="col">ID administrator</th></tr></thead>
        <tbody>{historyRows.map((entry,index) => <CreditRulesHistoryRow key={entry.changedAt + '-' + index} entry={entry}/>)}</tbody>
      </table></div>}
    </section>
  </section>
}

function readBonusSnapshot(value:string, key:BonusKey) {
  const enabled = value.match(new RegExp('\\b' + key + 'Enabled=(true|false)\\b'))
  const amount = value.match(new RegExp('\\b' + key + 'Amount=(\\d+)\\b'))
  return {enabled:enabled ? enabled[1] === 'true' : undefined, amount:amount ? Number(amount[1]) : undefined}
}

function BonusSnapshot({snapshot}:{snapshot:ReturnType<typeof readBonusSnapshot>}) {
  if (snapshot.enabled === undefined && snapshot.amount === undefined) return <span className="audit-unknown">Neînregistrat</span>
  return <span className="audit-snapshot">
    <span className={snapshot.enabled === undefined ? 'audit-unknown' : snapshot.enabled ? 'audit-enabled' : 'audit-disabled'}>
      {snapshot.enabled === undefined ? 'Stare neînregistrată' : snapshot.enabled ? 'Activ' : 'Inactiv'}
    </span>
    {snapshot.amount === undefined ? <span className="audit-unknown">Valoare neînregistrată</span> :
      <span className="audit-amount">{snapshot.amount.toLocaleString('ro-RO')} <Heart size={13} fill="currentColor" aria-hidden="true"/>
        <span className="sr-only">mulțumescuri</span></span>}
  </span>
}

function CreditRulesHistoryRow({entry}:{entry:CreditRuleChange}) {
  const changes = bonusDefinitions.flatMap(bonus => {
    const before = readBonusSnapshot(entry.previousRules,bonus.key), after = readBonusSnapshot(entry.newRules,bonus.key)
    return before.enabled !== after.enabled || before.amount !== after.amount ? [{...bonus,before,after}] : []
  })
  return <tr>
    <td data-label="Dată"><time dateTime={entry.changedAt}>
      <span>{new Date(entry.changedAt).toLocaleDateString('ro-RO')}</span>
      <small>{new Date(entry.changedAt).toLocaleTimeString('ro-RO')}</small>
    </time></td>
    <td data-label="Modificări">{changes.map(change => <div className="audit-rule" key={change.key}>
      <strong>{change.title}</strong><div className="audit-diff">
        <span><small>Înainte</small><BonusSnapshot snapshot={change.before}/></span>
        <ArrowRight size={16} aria-hidden="true"/>
        <span><small>După</small><BonusSnapshot snapshot={change.after}/></span>
      </div>
    </div>)}
      {changes.length === 0 && <p className="audit-unknown">Detaliile modificării nu sunt disponibile.</p>}
      <details className="audit-raw"><summary>Vezi datele înregistrate</summary>
        <p>Înainte: <code>{entry.previousRules}</code></p><p>După: <code>{entry.newRules}</code></p>
      </details>
    </td>
    <td data-label="ID administrator"><details className="audit-actor"><summary>{entry.actorId.slice(0,8)}…</summary>
      <code>{entry.actorId}</code></details></td>
  </tr>
}

const walletOperationLabels:Record<string,string> = {
  PUBLICATION_REWARD:'Bonus pentru publicarea anunțului',
  PROFILE_REWARD:'Bonus pentru completarea profilului', WELCOME_REWARD:'Bonus de bun venit',
  PURCHASE:'Achiziție', SALE:'Încasare după predare', REFUND:'Restituire',
}

function Wallet() {
  const [page,setPage] = useState(0)
  const {data,error} = useData<{
    balance:string; pendingIncoming:string; entries:{id:string; amount:string; createdAt:string; operation:string; referenceId:string | null; listingId:string | null; referenceTitle:string | null}[]; last:boolean
  }>('/api/v1/wallet?page=' + page)
  const formatter = new Intl.NumberFormat('ro-RO')
  return <section className="owned-listings">
    <h1>Portofel</h1>
    {error && <p role="alert">{error}</p>}
    {!data && !error && <p role="status">Se încarcă portofelul…</p>}
    {data && <>
      <div className="wallet-balances">
        <article className="wallet-balance wallet-balance-available">
          <h2>Sold disponibil</h2>
          <p className="wallet-balance-value"><strong>{formatter.format(BigInt(data.balance))}</strong><span>mulțumescuri</span></p>
        </article>
              <article className="wallet-balance">
          <h2>De primit după predare</h2>
          <p className="wallet-balance-value"><strong>{formatter.format(BigInt(data.pendingIncoming))}</strong><span>mulțumescuri</span></p>
        </article>
      </div>
      <h2>Istoric</h2>
      {data.entries.length === 0 && <p>Nu ai tranzacții pe această pagină.</p>}
      {data.entries.length > 0 && <div className="wallet-history">
        <table className="wallet-table" aria-label="Istoricul mulțumescurilor">
          <thead><tr>
            <th scope="col">Detalii</th>
            <th scope="col" className="wallet-amount">Valoare <span>(mulțumescuri)</span></th>
            <th scope="col" className="wallet-date">Dată</th>
          </tr></thead>
          <tbody>{data.entries.map(entry => <tr key={entry.id}>
            <td>
              {entry.referenceId && ['PURCHASE','SALE','REFUND'].includes(entry.operation) ?
                <Link to={'/transactions/' + entry.referenceId}>{entry.referenceTitle || 'Vezi tranzacția'}</Link> :
                entry.listingId ?
                  <Link to={'/listing/' + entry.listingId}>{entry.referenceTitle || 'Vezi anunțul'}</Link> :
                  entry.referenceTitle && <span>{entry.referenceTitle}</span>}
              <div className={walletOperationLabels[entry.operation] ? 'wallet-reason' : 'wallet-reason wallet-muted'}>
                {walletOperationLabels[entry.operation] ?? 'Motiv neînregistrat'}
              </div>
              <time className="wallet-mobile-date" dateTime={entry.createdAt}>
                {new Date(entry.createdAt).toLocaleString('ro-RO')}
              </time>
            </td>
            <td className={'wallet-amount ' + (entry.amount.startsWith('-') ? 'wallet-debit' : 'wallet-credit')}>
              {entry.amount.startsWith('-') ? '−' : '+'}{formatter.format(BigInt(entry.amount.startsWith('-') ? entry.amount.slice(1) : entry.amount))}
            </td>
            <td className="wallet-date"><time dateTime={entry.createdAt}>
              {new Date(entry.createdAt).toLocaleDateString('ro-RO')}
              <span>{new Date(entry.createdAt).toLocaleTimeString('ro-RO')}</span>
            </time></td>
          </tr>)}</tbody>
        </table>
      </div>}
    </>}
    {(page > 0 || data?.last === false) && <nav className="pagination" aria-label="Paginile istoricului">
      <button disabled={page === 0} onClick={() => setPage(page - 1)}>Înapoi</button>
      <button disabled={data?.last !== false} onClick={() => setPage(page + 1)}>Înainte</button>
    </nav>}
  </section>
}

function ReservationList() {
  const [params] = useSearchParams()
  const requestId = params.get('requestId')
  const [page,setPage] = useState(0)
  const [revision,setRevision] = useState(0)
  const [busy,setBusy] = useState(false)
  const [actionError,setActionError] = useState('')
  const {data,error} = useData<{content:Reservation[]; last:boolean}>(reservationUrl +
    (requestId ? '?requestId=' + encodeURIComponent(requestId) : '?page=' + page), revision)

  async function change(item:Reservation, status:ReservationStatus) {
    const confirmation = transactionConfirmation(item,status)
    if (confirmation && !window.confirm(confirmation)) return
    const id = item.id
    setBusy(true)
    setActionError('')
    try {
      await write(reservationUrl + '/' + id, JSON.stringify({status}), {'Content-Type':'application/json'}, 'PATCH')
    } catch (failure) {
      setActionError((failure as Error).message)
    } finally {
      setRevision(value => value + 1)
      setBusy(false)
    }
  }

  return <section className="owned-listings">
    <h1>Tranzacții și rezervări</h1>
    {requestId && <Link className="back" to="/requests" onClick={() => setPage(0)}>Vezi toate cererile</Link>}
    {(error || actionError) && <p role="alert">{error || actionError}</p>}
    {!data && !error && <p role="status">Se încarcă cererile…</p>}
    {data?.content.length === 0 && <p>Nu există cereri pe această pagină.</p>}
    {data?.content.map(item => <article className="owned-listing transaction-card" key={item.id}>
      <div className="transaction-card-heading">
        <h2><Link to={'/listing/' + item.listingId}>{item.title}</Link></h2>
        {item.purchasePrice != null && <p className="transaction-card-value">
          <strong>{item.purchasePrice.toLocaleString('ro-RO')}</strong><span>mulțumescuri</span>
        </p>}
      </div>
      <p className="transaction-card-status">{transactionLabel(item)}</p>
      <div className="transaction-card-footer">
        <Link className="transaction-details-link" to={'/transactions/' + item.id}>
          Vezi detaliile <ArrowRight size={16} aria-hidden="true"/>
        </Link>
        <div className="owned-actions">
          {item.received && item.status === 'PENDING' && <>
            <button className="button primary" disabled={busy} onClick={() => change(item,'ACCEPTED')}>Acceptă</button>
            <button className="button transaction-secondary" disabled={busy} onClick={() => change(item,'DECLINED')}>Refuză</button>
          </>}
          {!item.received && item.status === 'ACCEPTED' &&
            <button className="button primary" disabled={busy} onClick={() => change(item,'DELIVERED')}>Confirmă primirea</button>}
          {(item.status === 'ACCEPTED' || (!item.received && item.status === 'PENDING')) &&
            <button className="button transaction-secondary" disabled={busy} onClick={() => change(item,'CANCELLED')}>Anulează</button>}
        </div>
      </div>
    </article>)}
    {(page > 0 || data?.last === false) && <nav className="pagination" aria-label="Paginile cererilor">
      <button disabled={page === 0 || busy} onClick={() => setPage(page - 1)}>Înapoi</button>
      <button disabled={data?.last !== false || busy} onClick={() => setPage(page + 1)}>Înainte</button>
    </nav>}
  </section>
}

function Detail({signedIn,addToCart}:{signedIn:boolean; addToCart:(item:Listing) => void}) {
  const {state} = useLocation()
  const backTo = state?.catalogUrl ?? '/'
  const {id} = useParams()
  const {data:availability,error:availabilityError} = useData<ReservationAvailability[]>(availabilityUrl(id ? [id] : []), Number(signedIn))
  const reservation = availability?.find(state => state.listingId === id)
  const {data:item,error} = useData<Listing>(`/api/v1/listings/${id}`)
  const {data:photos,error:photoError} = useData<Photo[]>(`/api/v1/listings/${id}/photos`)
  const [selected,setSelected] = useState<string>()
  if (!item) return <p role={error ? 'alert' : 'status'}>{error ?? 'Se încarcă anunțul…'}</p>
  const photo = photos?.find(p => p.id === selected) ?? photos?.[0]
  return <><Link className="back" to={backTo}><ArrowLeft size={17}/> {state?.backLabel ?? 'Înapoi la catalog'}</Link><div className="detail">
    <div><div className="detail-photo"><Picture key={photo?.id ?? item.id} src={photo?.imageUrl ?? item.coverPhotoUrl} alt={item.title}/></div>
      {photoError && <p role="alert">{photoError}</p>}
      <div className="thumbnails">{photos?.map((p,index) => <button key={p.id} aria-label={`Vezi fotografia ${index+1}`} aria-pressed={p.id === photo?.id} onClick={() => setSelected(p.id)}><img src={p.thumbnailUrl} alt=""/></button>)}</div></div>
    <article>{signedIn && <FavoriteButton key={item.id} id={item.id}/>}<div className="category">{categoryLabels[item.category] ?? item.category} · {conditions[item.condition]}</div><h1>{item.title}</h1><strong>{item.priceCredits} de mulțumescuri</strong>
      <div className="detail-purchase">
        {reservation?.delivered ? <p className="reservation-status">Predat</p> :
          reservation?.reserved ? <p className="reservation-status">Rezervat</p> :
          reservation && !reservation.owned && (signedIn ?
            <Link className="button primary" to="/cart" onClick={() => addToCart(item)}>Adaugă în coș</Link> :
            <p>Autentifică-te din „Contul meu” pentru a adăuga obiectul în coș.</p>)}
        {signedIn && reservation && !reservation.owned && !reservation.delivered &&
          <Link className="button detail-contact" to={'/messages/listing/' + item.id}>Întreabă proprietarul</Link>}
        {availabilityError && <p role="alert">Disponibilitatea anunțului nu a putut fi verificată.</p>}
      </div>
      <p className="location"><MapPin size={17}/>{item.locality}</p>
      <p className="description">{item.description}</p>
    </article>
  </div></>
}

const profileUrl = '/api/v1/profile'
const profileFields = [
  {name:'firstName', label:'Prenume', max:100, required:true},
  {name:'lastName', label:'Nume', max:100, required:true},
  {name:'phone', label:'Telefon', max:40},
  {name:'street', label:'Stradă', max:160},
  {name:'streetNumber', label:'Număr', max:30},
  {name:'locality', label:'Localitate', max:120},
  {name:'addressDetails', label:'Bloc, scară, apartament', max:200},
] as const

type AccountProfile = {email:string | null; details:Partial<Record<typeof profileFields[number]['name'], string>>}

function ProfilePage() {
  const {data,error} = useData<AccountProfile>(profileUrl)
  const [status,setStatus] = useState('')
  const [saveError,setSaveError] = useState('')
  const [busy,setBusy] = useState(false)
  return <section className="form-page">
    <h1>Profilul meu</h1>
    {(error || saveError) && <p role="alert">{error || saveError}</p>}
    {data && <form onSubmit={async event => {
      event.preventDefault()
      const fields = Object.fromEntries(new FormData(event.currentTarget))
      setBusy(true)
      setStatus('')
      setSaveError('')
      try {
        await write(profileUrl, JSON.stringify(fields), {'Content-Type':'application/json'}, 'PUT')
        setStatus('Profilul a fost salvat.')
      } catch (failure) {
        setSaveError((failure as Error).message)
      } finally {
        setBusy(false)
      }
    }}>
      <label>E-mail de contact<input name="email" type="email" autoComplete="email"
        maxLength={254} defaultValue={data.email ?? ''} required/></label>
      <p>Adresa este preluată din cont la conectare și poate fi modificată aici.
        Modificarea nu schimbă contul folosit la autentificare.
        Confirmarea adresei de contact nu este disponibilă momentan.</p>
      {profileFields.map(field => <label key={field.name}>{field.label}
        <input name={field.name} type={field.name === 'phone' ? 'tel' : 'text'}
          maxLength={field.max} required={'required' in field} defaultValue={data.details[field.name] ?? ''}/>
      </label>)}
      <p>Telefonul și adresa sunt opționale pentru publicare.</p>
      <button className="button primary" disabled={busy}>Salvează profilul</button>
    </form>}
    <p role="status">{status}</p>
  </section>
}

function Publish({signedIn}:{signedIn:boolean}) {
  const {data:profile,error:profileError} = useData<AccountProfile>(signedIn ? profileUrl : undefined)
  const prices = usePriceOptions()
  const navigate = useNavigate()
  const [listing,setListing] = useState<Listing>()
  const [uploaded,setUploaded] = useState(0)
  const [error,setError] = useState('')
  const [busy,setBusy] = useState(false)
  async function submit(event:FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true);setError('')
    try {
      const photos = form.getAll('photos').filter((file):file is File => file instanceof File && file.size > 0)
      if (photos.length > 8 || photos.some(photo => photo.size > 10 * 1024 * 1024)) throw new Error('Alege cel mult opt fotografii de maximum 10 MB fiecare.')
      const data = Object.fromEntries(form.entries())
      delete data.photos
      if (!listing && (data.priceCredits === '' || !prices.values?.includes(Number(data.priceCredits)))) {
        throw new Error('Alege o valoare din lista de mulțumescuri.')
      }
      const item = listing ?? await write<Listing>('/api/v1/listings',JSON.stringify({...data,priceCredits:Number(data.priceCredits)}),{'Content-Type':'application/json'})
      setListing(item)
      for (const photo of photos.slice(uploaded)) {
        const body = new FormData();body.append('file',photo)
        await write(`/api/v1/listings/${item.id}/photos`,body)
        setUploaded(count => count+1)
      }
      navigate(`/listing/${item.id}`)
    } catch (failure) {
      setError((failure as Error).message)
      if (failure && typeof failure === 'object' && 'allowedPrices' in failure) prices.reload()
    }
    finally {setBusy(false)}
  }
  return <section className="form-page"><Link className="back" to="/"><ArrowLeft size={17}/> Înapoi la catalog</Link><h1>Donează un obiect</h1>
    {signedIn && profileError && <p role="alert">{profileError}</p>}
    {signedIn && profile && (!profile.email || !profile.details.firstName || !profile.details.lastName) &&
      <p>Completează numele, prenumele și e-mailul înainte de publicare. <Link to="/profile">Deschide profilul</Link></p>}
    {signedIn ? profile?.email && profile.details.firstName && profile.details.lastName && <form onSubmit={submit}>
      <fieldset disabled={busy || !!listing}><label>Titlu<input name="title" maxLength={160} required/></label>
      <label>Descriere<textarea name="description" maxLength={5000} required/></label>
      <div className="form-grid"><label>Categorie<CategorySelect/></label><label>Stare<select name="condition">{Object.entries(conditions).map(([value,label]) => <option key={value} value={value}>{label}</option>)}</select></label>
      <label>Localitate<input name="locality" maxLength={120} required/></label><ListingPriceSelect options={prices}/></div></fieldset>
      <label>Fotografii<input type="file" name="photos" accept="image/jpeg,image/png" multiple aria-describedby="photo-hint" onChange={() => setUploaded(0)}/></label>
      <p id="photo-hint">Poți adăuga până la opt fotografii JPEG sau PNG. Prima va fi coperta.</p>
      {error && <p role="alert">{error}</p>}{listing && <Link to={`/listing/${listing.id}`}>Vezi anunțul publicat</Link>}
      <button className="button primary" disabled={busy || (!listing && !prices.values)}>{busy ? 'Se salvează…' : listing ? 'Reîncearcă încărcarea fotografiilor' : 'Publică anunțul'} <ArrowUpRight size={17}/></button>
    </form> : <p>Autentifică-te pentru a publica un anunț.</p>}
  </section>
}


function MyListings() {
  const [params, setParams] = useSearchParams()
  const [revision, setRevision] = useState(0)
  const page = Math.min(100000, Math.max(0, Math.trunc(Number(params.get('page')) || 0)))
  const {data, error} = useData<Page>('/api/v1/listings/mine?size=12&page=' + page, revision)
  const {data:availability, error:availabilityError} = useData<ReservationAvailability[]>(
    availabilityUrl(data?.content.map(item => item.id)), revision)

  function refresh(afterDelete = false) {
    if (afterDelete && data?.content.length === 1 && page > 0) {
      setParams({page: String(page - 1)})
    } else {
      setRevision(value => value + 1)
    }
  }

  return <section className="owned-listings">
    <h1>Donațiile mele</h1>
    {error && <p role="alert">{error}</p>}
    {!data && !error && <p role="status">Se încarcă anunțurile…</p>}
    {data?.content.length === 0 && <p>{page > 0 ? 'Nu există anunțuri pe această pagină.' : 'Încă nu ai publicat niciun anunț.'}</p>}
    {availabilityError && <p role="alert">Disponibilitatea anunțurilor nu a putut fi verificată. <button className="quiet" onClick={() => refresh()}>Reîncearcă</button></p>}
    {data?.content.map(item => <OwnedListing key={item.id} item={item}
      availability={availability?.find(status => status.listingId === item.id)} refresh={refresh}/>)}
    {data && (page > 0 || !data.last) && <nav className="pagination" aria-label="Paginile donațiilor mele">
      <button disabled={page === 0} onClick={() => setParams({page: String(page - 1)})}>Înapoi</button>
      <button disabled={data.last} onClick={() => setParams({page: String(page + 1)})}>Înainte</button>
    </nav>}
  </section>
}

function OwnedListing({item, availability, refresh}:{
  item:Listing; availability?:ReservationAvailability; refresh:(afterDelete?:boolean) => void
}) {
  const editable = availability?.sold === false
  const [panel, setPanel] = useState<'edit' | 'photos'>()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const prices = usePriceOptions(panel === 'edit')
  const url = '/api/v1/listings/' + item.id

  async function mutate(action:() => Promise<unknown>, afterDelete = false) {
    setBusy(true)
    setError('')
    try {
      await action()
      refresh(afterDelete)
    } catch (failure) {
      setError((failure as Error).message)
      if (failure && typeof failure === 'object' && 'allowedPrices' in failure) prices.reload()
    } finally {
      setBusy(false)
    }
  }

  function save(event:FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const fields = Object.fromEntries(new FormData(event.currentTarget))
    if (fields.priceCredits === '' || !prices.values?.includes(Number(fields.priceCredits))) {
      setError('Alege o valoare din lista de mulțumescuri.')
      return
    }
    const body = JSON.stringify({...fields, priceCredits:Number(fields.priceCredits)})
    void mutate(() => write(url, body, {
      'Content-Type':'application/json', 'If-Match':'"' + item.version + '"',
    }, 'PUT'))
  }

  return <article className="owned-listing">
    <div className="owned-heading">
      <div className="owned-cover"><Picture src={item.coverPhotoUrl} alt=""/></div>
      <div><h2><Link to={'/listing/' + item.id}>{item.title}</Link></h2>
        <p>{item.priceCredits} de mulțumescuri · {item.locality}</p></div>
    </div>
    {availability?.sold && <p className="reservation-status">{availability.delivered ? 'Predat' : 'Achiziționat · de predat'}</p>}
    {editable && <div className="owned-actions">
      <button className="quiet" disabled={busy} onClick={() => setPanel(panel === 'edit' ? undefined : 'edit')}>Editează</button>
      <button className="quiet" disabled={busy} onClick={() => setPanel(panel === 'photos' ? undefined : 'photos')}>Gestionează fotografiile</button>
      <button className="quiet danger" disabled={busy} onClick={() => {
        if (window.confirm('Ștergi acest anunț și fotografiile lui?')) {
          void mutate(() => write(url, undefined, {'If-Match':'"' + item.version + '"'}, 'DELETE'), true)
        }
      }}>Șterge anunțul</button>
    </div>}
    {error && <p role="alert">{error} <button className="quiet" onClick={() => refresh()}>Reîncarcă anunțurile</button></p>}
    {editable && panel === 'edit' && <form className="owned-form" onSubmit={save}>
      <label>Titlu<input name="title" defaultValue={item.title} maxLength={160} required/></label>
      <label>Descriere<textarea name="description" defaultValue={item.description} maxLength={5000} required/></label>
      <div className="form-grid">
        <label>Categorie<CategorySelect value={item.category}/></label>
        <label>Stare<select name="condition" defaultValue={item.condition}>
          {Object.entries(conditions).map(([value,label]) => <option key={value} value={value}>{label}</option>)}
        </select></label>
        <label>Localitate<input name="locality" defaultValue={item.locality} maxLength={120} required/></label>
        <ListingPriceSelect options={prices} initialValue={item.priceCredits}/>
      </div>
      <button className="button primary" disabled={busy || !prices.values}>Salvează modificările</button>
    </form>}
    {editable && panel === 'photos' && <OwnedPhotos url={url} onChanged={() => refresh()}/>}
  </article>
}

function OwnedPhotos({url,onChanged}:{url:string;onChanged:() => void}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const {data, error:loadError} = useData<Photo[]>(url + '/photos')

  async function change(action:() => Promise<unknown>) {
    setBusy(true)
    setError('')
    try {
      await action()
      onChanged()
    } catch (failure) {
      setError((failure as Error).message)
    } finally {
      setBusy(false)
    }
  }

  return <section className="owned-photos" aria-label="Fotografiile anunțului">
    {(error || loadError) && <p role="alert">{error || loadError}</p>}
    {data && <div className="owned-photo-grid">{data.map((photo,index) => <div key={photo.id}>
      <img src={photo.thumbnailUrl} alt={'Fotografia ' + (index + 1)}/>
      {index === 0 ? <span>Copertă</span> : <button disabled={busy} onClick={() =>
        void change(() => write(url + '/photos/' + photo.id + '/cover', undefined, {}, 'PUT'))
      }>Alege ca poză de copertă</button>}
      <button className="danger" disabled={busy} onClick={() => {
        if (window.confirm('Ștergi această fotografie?')) {
          void change(() => write(url + '/photos/' + photo.id, undefined, {}, 'DELETE'))
        }
      }}>Șterge fotografia</button>
    </div>)}</div>}
    {data && data.length < 8 && <form className="owned-form" onSubmit={event => {
      event.preventDefault()
      const body = new FormData(event.currentTarget)
      void change(() => write(url + '/photos', body))
    }}>
      <label>Adaugă o fotografie<input name="file" type="file" accept="image/jpeg,image/png" required/></label>
      <button className="button primary" disabled={busy}>Încarcă fotografia</button>
    </form>}
  </section>
}


function FavoriteButton({id, initiallySaved, onRemoved}:{id:string; initiallySaved?:boolean; onRemoved?:() => void}) {
  const [saved, setSaved] = useState(initiallySaved)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const url = '/api/v1/favorites/' + id

  useEffect(() => {
    if (initiallySaved !== undefined) return
    const controller = new AbortController()
    request<{saved:boolean}>(url, {signal:controller.signal}).then(result => setSaved(result.saved), failure => {
      if (!controller.signal.aborted) setError(failure.message)
    })
    return () => controller.abort()
  }, [url, initiallySaved])

  async function toggle() {
    setBusy(true)
    setError('')
    try {
      await write(url, undefined, {}, saved ? 'DELETE' : 'PUT')
      setSaved(!saved)
      if (saved) onRemoved?.()
    } catch (failure) {
      setError((failure as Error).message)
    } finally {
      setBusy(false)
    }
  }

  return <div className="favorite-control">
    <button type="button" className="favorite-button" aria-pressed={saved ?? false}
      aria-label={saved ? 'Elimină din favorite' : 'Adaugă la favorite'}
      disabled={busy || saved === undefined} onClick={toggle}>
      <Heart size={20} fill={saved ? 'currentColor' : 'none'}/>
    </button>
    {error && <p role="alert">{error}</p>}
  </div>
}

function Favorites() {
  const [params, setParams] = useSearchParams()
  const [revision, setRevision] = useState(0)
  const page = Math.min(100000, Math.max(0, Math.trunc(Number(params.get('page')) || 0)))
  const {data,error} = useData<Page>('/api/v1/favorites?size=12&page=' + page, revision)

  function afterRemoval() {
    if (page > 0 && data?.content.length === 1) setParams({page:String(page - 1)})
    else setRevision(value => value + 1)
  }

  return <section className="catalog">
    <div className="section-head"><h2>Favorite</h2></div>
    {error && <p role="alert">{error}</p>}
    {!data && !error && <p role="status">Se încarcă favoritele…</p>}
    {data?.content.length === 0 && <p>{page ? 'Nu există favorite pe această pagină.' : 'Apasă pe inimă pentru a salva anunțuri aici.'}</p>}
    <div className="grid">{data?.content.map(item => <div className="favorite-card" key={item.id}>
      <Link className="card" to={'/listing/' + item.id} state={{catalogUrl:{pathname:'/favorites',search:params.toString()},backLabel:'Înapoi la favorite'}}>
        <div className="card-photo"><Picture src={item.coverPhotoUrl} alt={item.title}/></div>
        <div className="card-copy"><h3>{item.title}</h3><strong>{item.priceCredits} <small>mulțumescuri</small></strong></div>
      </Link>
      <FavoriteButton id={item.id} initiallySaved onRemoved={afterRemoval}/>
    </div>)}</div>
    {data && (page > 0 || !data.last) && <nav className="pagination" aria-label="Paginile favoritelor">
      <button disabled={page === 0} onClick={() => setParams({page:String(page - 1)})}>Înapoi</button>
      <button disabled={data.last} onClick={() => setParams({page:String(page + 1)})}>Înainte</button>
    </nav>}
  </section>
}

function loadCart(accountId:string):Listing[] {
  try {
    const items:unknown = JSON.parse(localStorage.getItem('multumescu.cart.' + accountId) ?? '[]')
    if (!Array.isArray(items)) return []
    return items.flatMap(item => {
      const priceCredits = item?.priceCredits ?? item?.priceCredits
      return typeof item?.id === 'string' && typeof item.title === 'string' &&
        Number.isSafeInteger(priceCredits) && priceCredits >= 0 ? [{...item, priceCredits}] : []
    })
  } catch {
    return []
  }
}

type AuthMode = 'login' | 'register' | 'forgot' | 'confirm' | 'reset'

function AuthForm({initialMode,token,onLogin,onBrowse,titleId}:{initialMode:AuthMode; token?:string;
  onLogin:() => Promise<void>; onBrowse?:() => void; titleId?:string}) {
  const [mode,setMode] = useState(initialMode)
  const [status,setStatus] = useState('')
  const [error,setError] = useState('')
  const [busy,setBusy] = useState(false)
  const [email,setEmail] = useState('')
  const [password,setPassword] = useState('')
  const [visible,setVisible] = useState(false)
  const id = useId()
  const active = useRef(true)
  useEffect(() => {
    active.current = true
    return () => { active.current = false }
  }, [])
  const entry = mode === 'login' || mode === 'register'
  const passwordRequired = mode === 'login' || mode === 'register' || mode === 'reset'
  const titles = {login:'Bine ai venit!', register:'Bine ai venit!', forgot:'Ai uitat parola?',
    confirm:'Confirmă contul', reset:'Alege o parolă nouă'}
  const descriptions = {
    login:'Intră în cont și dă mai departe lucrurile bune.',
    register:'Alătură-te comunității Multumescu.',
    forgot:'Introdu adresa de e-mail a contului tău.',
    confirm:'Finalizează confirmarea adresei tale de e-mail.',
    reset:'Alege o parolă sigură pentru contul tău.',
  }
  const actions = {login:'Intră în cont', register:'Creează cont', forgot:'Trimite linkul de resetare',
    confirm:'Confirmă adresa', reset:'Salvează parola'}
  function changeMode(next:AuthMode) {
    if (busy) return
    setMode(next)
    setStatus('')
    setError('')
    setPassword('')
    setVisible(false)
  }
  return <div className="auth-card">
    <div className="auth-welcome">
      <span className="brand-symbol auth-brand-symbol" aria-hidden="true"><img src={brandReference} alt=""/></span>
      <div><h2 id={titleId ?? id + '-title'}>{titles[mode]}</h2><p>{descriptions[mode]}</p></div>
    </div>
    {entry && <div className="auth-mode-switch" role="group" aria-label="Alege conectarea sau un cont nou">
      <button type="button" aria-pressed={mode === 'login'} disabled={busy}
        onClick={() => changeMode('login')}>Conectare</button>
      <button type="button" aria-pressed={mode === 'register'} disabled={busy}
        onClick={() => changeMode('register')}>Cont nou</button>
    </div>}
    <form className="auth-form" aria-busy={busy} onSubmit={async event => {
      event.preventDefault()
      const fields = Object.fromEntries(new FormData(event.currentTarget))
      const payload = mode === 'confirm' || mode === 'reset' ? {...fields,token} : fields
      setBusy(true)
      setStatus('')
      setError('')
      try {
        await write('/api/v1/auth/email/' + (mode === 'confirm' ? 'verify' : mode),
          JSON.stringify(payload), {'Content-Type':'application/json'})
        if (mode === 'login') await onLogin()
        else if (active.current) setStatus(mode === 'confirm' ? 'Adresa a fost confirmată. Te poți conecta.' :
          mode === 'reset' ? 'Parola a fost schimbată. Te poți conecta.' : 'Verifică e-mailul pentru a continua.')
      } catch (failure) {
        if (active.current) setError((failure as Error).message)
      } finally {
        if (active.current) setBusy(false)
      }
    }}>
      <fieldset disabled={busy || !!status}>
        {mode !== 'confirm' && mode !== 'reset' && <div className="auth-field">
          <label htmlFor={id + '-email'}>E-mail</label>
          <input id={id + '-email'} name="email" type="email" autoComplete="email"
            autoCapitalize="none" spellCheck={false} maxLength={254} required
            value={email} onChange={event => setEmail(event.target.value)}/>
        </div>}
        {passwordRequired && <div className="auth-field">
          <label htmlFor={id + '-password'}>{mode === 'reset' ? 'Parolă nouă' : 'Parolă'}</label>
          <div className="auth-password-control">
            <input id={id + '-password'} name="password" type={visible ? 'text' : 'password'}
              minLength={12} maxLength={128} autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
              aria-describedby={mode === 'login' ? undefined : id + '-password-hint'} required
              value={password} onChange={event => setPassword(event.target.value)}/>
            <button className="auth-password-toggle" type="button" aria-pressed={visible}
              aria-label={visible ? 'Ascunde parola' : 'Arată parola'} onClick={() => setVisible(value => !value)}>
              {visible ? <EyeOff size={17} aria-hidden="true"/> : <Eye size={17} aria-hidden="true"/>}
              <span>{visible ? 'Ascunde' : 'Arată'}</span>
            </button>
          </div>
          {mode !== 'login' && <p id={id + '-password-hint'} className="auth-hint">Între 12 și 128 de caractere.</p>}
        </div>}
        {error && <p className="auth-feedback auth-error" role="alert">{error}</p>}
        {status && <p className="auth-feedback auth-success" role="status">{status}</p>}
        <button className="button primary auth-submit" disabled={busy || !!status}>
          {busy ? 'Se procesează…' : actions[mode]} {!busy && <ArrowRight size={17} aria-hidden="true"/>}
        </button>
      </fieldset>
    </form>
    {mode === 'login' && <button type="button" className="auth-text-action" disabled={busy}
      onClick={() => changeMode('forgot')}>Ai uitat parola?</button>}
    {!entry && <button type="button" className="auth-text-action" disabled={busy}
      onClick={() => changeMode('login')}><ArrowLeft size={15} aria-hidden="true"/> Înapoi la conectare</button>}
    {entry && <>
      <div className="auth-divider"><span>sau</span></div>
      <a className="button auth-google" href="/oauth2/authorization/google" aria-disabled={busy}
        tabIndex={busy ? -1 : undefined} onClick={event => {if (busy) event.preventDefault()}}>
        <span className="auth-google-symbol" aria-hidden="true">G</span> Continuă cu Google
      </a>
    </>}
    {onBrowse && <button type="button" className="button auth-visitor" disabled={busy}
      onClick={onBrowse}>Explorează ca vizitator</button>}
    <p className="auth-footer-note">{mode === 'register' ?
      'Contul creat cu e-mail se activează după confirmarea adresei.' :
      'Poți explora anunțurile fără cont. Conectează-te pentru a publica, salva favorite și trimite mesaje.'}</p>
    <p className="auth-legal-links"><Link to="/terms" onClick={onBrowse}>Termeni și condiții</Link><Link to="/privacy" onClick={onBrowse}>Confidențialitate</Link><Link to="/cookies" onClick={onBrowse}>Cookies</Link></p>
  </div>
}

function AuthLink({onLogin}:{onLogin:() => Promise<void>}) {
  const {action,token} = useParams()
  if (action !== 'confirm' && action !== 'reset') return <p>Link invalid.</p>
  return <section className="form-page"><AuthForm key={token} initialMode={action} token={token} onLogin={onLogin}/></section>
}

function App() {
  const [account,setAccount] = useState<{id:string; picture?:string | null; administrator?:boolean}>()
  const [sessionMessage,setSessionMessage] = useState('')
  useEffect(() => {
    const expired = () => {
      if (account) setSessionMessage('Sesiunea a expirat. Conectează-te din nou.')
      setAccount(undefined)
    }
    window.addEventListener('multumescu-session-expired', expired)
    return () => window.removeEventListener('multumescu-session-expired', expired)
  }, [account])
  const [authMode,setAuthMode] = useState<AuthMode>('login')
  const [authOpen,setAuthOpen] = useState(false)
  const [authOpening,setAuthOpening] = useState(0)
  const authOpeningRef = useRef(0)
  const authDialog = useRef<HTMLDialogElement>(null)
  const finishLogin = async (expectedOpening?:number) => {
    setAccount(await request<{id:string; picture?:string | null; administrator?:boolean}>('/api/v1/auth/me'))
    setSessionMessage('')
    if (expectedOpening === undefined || authOpeningRef.current === expectedOpening) authDialog.current?.close()
    if (expectedOpening === undefined && location.hash.startsWith('#/auth/')) location.replace('#/')
  }
  const [failedPicture,setFailedPicture] = useState<string>()
  const signedIn = !!account
  const [chatConnection,setChatConnection] = useState<ChatConnection>('connecting')
  const [chatRevision,setChatRevision] = useState(0)
  const refreshChat = () => setChatRevision(value => value + 1)
  const {data:chatUnread} = useData<{count:number}>(signedIn ? chatUrl + '/unread-count' : undefined, chatRevision)
  useEffect(() => {
    if (!signedIn) return
    let socket:WebSocket | undefined
    let retry:number | undefined
    let stopped = false
    const refresh = () => setChatRevision(value => value + 1)
    function connect() {
      const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
      socket = new WebSocket(protocol + '//' + location.host + chatUrl + '/live/events')
      socket.onopen = () => {setChatConnection('connected');refresh()}
      socket.onmessage = refresh
      socket.onclose = event => {
        if (event.code === 1008) {
          window.dispatchEvent(new Event('multumescu-session-expired'))
          return
        }
        if (!stopped) {
          setChatConnection(navigator.onLine ? 'reconnecting' : 'offline')
          retry = window.setTimeout(connect, 3000)
        }
      }
    }
    connect()
    window.addEventListener('focus', refresh)
    return () => {
      stopped = true
      window.clearTimeout(retry)
      socket?.close()
      window.removeEventListener('focus', refresh)
    }
  }, [account?.id,signedIn])
  const [carts,setCarts] = useState<Record<string,Listing[]>>({})
  const cart = account ? carts[account.id] ?? loadCart(account.id) : []
  function updateCart(update:(items:Listing[]) => Listing[]) {
    if (!account) return
    const items = update(cart)
    setCarts(current => ({...current,[account.id]:items}))
    try {
      localStorage.setItem('multumescu.cart.' + account.id, JSON.stringify(items))
    } catch {
      // Keep the cart usable in memory when browser storage is unavailable.
    }
  }
  const [unread,setUnread] = useState(0)
  const [notificationRevision,setNotificationRevision] = useState(0)
  useEffect(() => {
    if (!account?.id) { setUnread(0); return }
    const controller = new AbortController()
    function refresh() {
      request<{count:number}>(notificationsUrl + '/unread-count', {signal:controller.signal})
        .then(result => { if (!controller.signal.aborted) setUnread(result.count) }, () => {})
    }
    refresh()
    const timer = window.setInterval(refresh, 30000)
    window.addEventListener('focus', refresh)
    return () => {
      controller.abort()
      window.clearInterval(timer)
      window.removeEventListener('focus', refresh)
    }
  }, [account?.id, notificationRevision])
  const [loginError,setLoginError] = useState('')
  useEffect(() => {
    const controller = new AbortController()
    request<{id:string; picture?:string | null; administrator?:boolean}>('/api/v1/auth/me', {signal:controller.signal})
      .then(setAccount, () => {})
    return () => controller.abort()
  },[])
  return <HashRouter><header><div className="nav"><div className="nav-identity">
    <Link className="brand" to="/"><div className="brand-symbol"><img src={brandReference} alt=""/></div>multumescu</Link>
    <div className="brand-tagline">Partenerul tău<br/>de fapte bune</div>
  </div>
    <div className="nav-actions">
      {signedIn && <Link className="notification-link" to="/notifications" title="Notificări"
        aria-label={unread > 0 ? `Notificări: ${unread} necitite` : 'Notificări'}>
        <Bell size={21} aria-hidden="true"/>
        {unread > 0 && <span className="notification-indicator" aria-hidden="true"/>}
      </Link>}
      {signedIn && <Link className="notification-link" to="/messages" aria-label="Mesaje" title="Mesaje">
        <MessageCircle size={21} aria-hidden="true"/>
        {!!chatUnread?.count && <span className="notification-indicator" aria-hidden="true"/>}
      </Link>}
      {signedIn && <Link className="notification-link" to="/cart" title="Coșul meu"
        aria-label={`Coșul meu, ${cart.length} ${cart.length === 1 ? 'obiect' : 'obiecte'}`}>
        <ShoppingCart size={21} aria-hidden="true"/>
        {cart.length > 0 && <span className="cart-count" aria-hidden="true">{cart.length}</span>}
      </Link>}
      <details className="account-menu" onBlur={event => {
        if (!event.currentTarget.contains(event.relatedTarget)) event.currentTarget.open = false
      }} onKeyDown={event => {
        if (event.key === 'Escape' && event.currentTarget.open) {
          event.currentTarget.open = false
          event.currentTarget.querySelector('summary')?.focus()
        }
      }}>
        <summary aria-label={signedIn ? 'Contul meu, autentificat' : 'Contul meu'}>
          {account ? <span className="account-avatar">
            {account.picture && account.picture !== failedPicture ?
              <img src={account.picture} alt="" referrerPolicy="no-referrer" onError={() => setFailedPicture(account.picture ?? undefined)}/> :
              <UserRound size={16} aria-hidden="true"/>}
          </span> : <UserRound size={18} aria-hidden="true"/>}
          Contul meu <ChevronDown size={15} className="account-chevron" aria-hidden="true"/>
        </summary>
        <nav aria-label="Opțiunile contului" className="account-panel" onClick={event => {
          if ((event.target as Element).closest('a,button')) {
            const menu = event.currentTarget.closest('details')
            if (menu) {
              menu.open = false
              menu.querySelector('summary')?.focus()
            }
          }
        }}>
          {signedIn ? <>
            <Link to="/profile"><UserRound size={17}/> Profilul meu</Link>
            <Link to="/favorites"><Heart size={17}/> Favorite</Link>
            <Link to="/my-listings"><Package size={17}/> Donațiile mele</Link>
            <Link to="/requests"><ClipboardList size={17}/> Tranzacțiile mele</Link>
            <Link to="/wallet"><WalletIcon size={17} aria-hidden="true"/> Portofel</Link>
            {account?.administrator && <Link to="/admin/credit-rules"><ClipboardList size={17}/> Administrare</Link>}
            <button type="button" className="account-logout" onClick={() => {
              write('/api/v1/auth/logout','').then(() => setAccount(undefined), error => setLoginError(error.message))
            }}><LogOut size={17}/> Deconectare</button>
          </> : <button type="button" onClick={() => {
            setAuthMode('login')
            setAuthOpen(true)
            authOpeningRef.current += 1
            setAuthOpening(authOpeningRef.current)
            authDialog.current?.showModal()
          }}>Înregistrare | Conectare</button>}
        </nav>
      </details>
      <Link className="button primary" to="/publish"><Plus size={19}/> Donează un obiect</Link></div>
  </div></header><main>
    {loginError && <p role="alert">{loginError}</p>}
    {sessionMessage && <p role="status">{sessionMessage}</p>}
    <dialog ref={authDialog} className="auth-dialog" aria-labelledby="auth-dialog-title" onClose={() => setAuthOpen(false)}>
      <button type="button" className="auth-close" autoFocus aria-label="Închide" onClick={() => authDialog.current?.close()}>×</button>
      {authOpen && <AuthForm key={authOpening} initialMode={authMode} onLogin={() => finishLogin(authOpening)}
        titleId="auth-dialog-title" onBrowse={() => authDialog.current?.close()}/>}
    </dialog>
    <Routes>
      <Route path="/data-deletion" element={<DataDeletionPage/>}/>
      <Route path="/privacy" element={<PrivacyPolicyPage/>}/>
      <Route path="/terms" element={<TermsPage/>}/>
      <Route path="/cookies" element={<CookiesPage/>}/>
      <Route path="/auth/:action/:token" element={<AuthLink onLogin={finishLogin}/>}/>
      <Route path="/messages" element={signedIn ? <ChatInbox revision={chatRevision} connection={chatConnection}/> : <p>Autentifică-te pentru a vedea mesajele.</p>}/>
      <Route path="/messages/listing/:listingId" element={signedIn ? <ChatThread revision={chatRevision} onRead={refreshChat} connection={chatConnection}/> : <p>Autentifică-te pentru a trimite mesaje.</p>}/>
      <Route path="/messages/:conversationId" element={signedIn ? <ChatThread revision={chatRevision} onRead={refreshChat} connection={chatConnection}/> : <p>Autentifică-te pentru a vedea conversația.</p>}/><Route path="/cart" element={signedIn ? <Cart key={account?.id} items={cart} replace={item => updateCart(current => current.map(existing => existing.id === item.id ? item : existing))} remove={id => updateCart(items => items.filter(item => item.id !== id))} clear={() => updateCart(() => [])}/> : <p>Autentifică-te pentru a vedea coșul.</p>}/><Route path="/admin/credit-rules" element={account?.administrator ? <CreditRulesAdmin/> : <p>Acces disponibil administratorilor.</p>}/><Route path="/profile" element={signedIn ? <ProfilePage/> : <p>Autentifică-te pentru a vedea profilul.</p>}/><Route path="/wallet" element={signedIn ? <Wallet/> : <p>Autentifică-te pentru a vedea portofelul.</p>}/><Route path="/notifications" element={signedIn ? <NotificationInbox onRead={() => setNotificationRevision(value => value + 1)}/> : <p>Autentifică-te pentru a vedea notificările.</p>}/><Route path="/transactions/:id" element={signedIn ? <TransactionDetail/> : <p>Autentifică-te pentru a vedea tranzacția.</p>}/><Route path="/requests" element={signedIn ? <ReservationList/> : <p>Autentifică-te pentru a vedea cererile.</p>}/><Route path="/favorites" element={signedIn ? <Favorites/> : <p>Autentifică-te pentru a vedea favoritele.</p>}/><Route path="/my-listings" element={signedIn ? <MyListings/> : <p>Autentifică-te pentru a gestiona anunțurile.</p>}/><Route path="/" element={<Catalog signedIn={signedIn} addToCart={item => updateCart(items => [...items.filter(existing => existing.id !== item.id),item])}/>}/><Route path="/listing/:id" element={<Detail signedIn={signedIn} addToCart={item => updateCart(items => [...items.filter(existing => existing.id !== item.id),item])}/>}/><Route path="/publish" element={<Publish signedIn={signedIn}/>}/></Routes>
  </main><SiteFooter brandImage={brandReference}/></HashRouter>
}

createRoot(document.getElementById('root')!).render(<App/>)
