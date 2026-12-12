import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import api from '../lib/api'
import { useAuth } from '../auth/AuthContext'
import { CampaignApplicationsPanel, CampaignApplyForm } from '../applications/ApplicationPages'

const emptyFilters = { category: '', location: '', minimumBudget: '', maximumBudget: '' }
const statuses = { OPEN: 'Open', CLOSED: 'Closed', COMPLETED: 'Completed' }
const currencyNumber = value => Number(value).toLocaleString(undefined, { maximumFractionDigits: 2 })
const requestBody = campaign => ({
  title: campaign.title,
  description: campaign.description,
  category: campaign.category,
  location: campaign.location,
  budget: Number(campaign.budget),
  ...(campaign.status ? { status: campaign.status } : {}),
})

function errorMessage(error) {
  const data = error.response?.data
  if (data?.errors) return Object.values(data.errors).join(' ')
  return data?.message || 'Something went wrong. Please try again.'
}

function StatusBadge({ status }) {
  const style = status === 'OPEN' ? 'bg-teal-50 text-teal-800' : status === 'CLOSED' ? 'bg-slate-100 text-slate-600' : 'bg-amber-50 text-amber-800'
  return <span className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ${style}`}>{statuses[status] || status}</span>
}

function CampaignCard({ campaign, onDelete, onClose }) {
  const { user } = useAuth()
  const ownCampaign = user.role === 'BUSINESS' && campaign.businessId === user.id
  return <article className="flex h-full flex-col rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
    <div className="flex items-start justify-between gap-3">
      <div><p className="text-xs font-semibold uppercase tracking-wide text-teal-700">{campaign.category}</p><h2 className="mt-2 text-lg font-semibold text-slate-900">{campaign.title}</h2></div>
      <StatusBadge status={campaign.status} />
    </div>
    <p className="mt-3 line-clamp-3 text-sm leading-6 text-slate-600">{campaign.description}</p>
    <dl className="mt-5 grid grid-cols-2 gap-x-4 gap-y-3 text-sm">
      <div><dt className="text-slate-500">Location</dt><dd className="mt-0.5 font-medium text-slate-800">{campaign.location}</dd></div>
      <div><dt className="text-slate-500">Budget</dt><dd className="mt-0.5 font-medium text-slate-800">{currencyNumber(campaign.budget)}</dd></div>
    </dl>
    <div className="mt-auto flex flex-wrap gap-2 border-t border-slate-100 pt-5 mt-5">
      {ownCampaign ? <>
        <Link to={`/campaigns/${campaign.id}/edit`} className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50">Edit</Link>
        {campaign.status === 'OPEN' && <button onClick={() => onClose(campaign)} className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50">Close campaign</button>}
        <button onClick={() => onDelete(campaign)} className="rounded-lg px-3 py-2 text-sm font-medium text-red-700 hover:bg-red-50">Delete</button>
      </> : <Link to={`/campaigns/${campaign.id}`} className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50">View details</Link>}
    </div>
  </article>
}

function CampaignGrid({ campaigns, onDelete, onClose }) {
  if (!campaigns.length) return <div className="rounded-xl border border-dashed border-slate-300 bg-white px-6 py-14 text-center text-slate-600">No campaigns found.</div>
  return <div className="grid grid-cols-1 gap-5 md:grid-cols-2 xl:grid-cols-3">{campaigns.map(campaign => <CampaignCard key={campaign.id} campaign={campaign} onDelete={onDelete} onClose={onClose} />)}</div>
}

function useCampaignActions(reload) {
  const [actionError, setActionError] = useState('')
  const [workingId, setWorkingId] = useState('')
  async function remove(campaign) {
    if (!window.confirm(`Delete “${campaign.title}”?`)) return
    setWorkingId(campaign.id); setActionError('')
    try { await api.delete(`/campaigns/${campaign.id}`); await reload() }
    catch (error) { setActionError(errorMessage(error)) }
    finally { setWorkingId('') }
  }
  async function close(campaign) {
    setWorkingId(campaign.id); setActionError('')
    try { await api.put(`/campaigns/${campaign.id}`, { ...requestBody(campaign), status: 'CLOSED' }); await reload() }
    catch (error) { setActionError(errorMessage(error)) }
    finally { setWorkingId('') }
  }
  return { actionError, workingId, remove, close }
}

export function MarketplacePage({ mine = false }) {
  const { user } = useAuth()
  const [searchParams, setSearchParams] = useSearchParams()
  const [campaigns, setCampaigns] = useState([])
  const [filters, setFilters] = useState(() => Object.fromEntries(Object.keys(emptyFilters).map(key => [key, searchParams.get(key) || ''])))
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const reload = useCallback(async (params = searchParams) => {
    setLoading(true); setError('')
    try {
      const query = Object.fromEntries(params.entries())
      if (mine) query.mine = 'true'
      const { data } = await api.get('/campaigns', { params: query })
      setCampaigns(data)
    } catch (requestError) { setError(errorMessage(requestError)) }
    finally { setLoading(false) }
  }, [mine, searchParams])
  const actions = useCampaignActions(reload)

  useEffect(() => { reload(searchParams) }, [reload, searchParams])

  function submitFilters(event) {
    event.preventDefault()
    const next = Object.fromEntries(Object.entries(filters).filter(([, value]) => value.trim() !== ''))
    setSearchParams(next)
  }

  return <section className="mx-auto max-w-6xl px-5 py-10 sm:px-8 sm:py-14">
    <div className="flex flex-wrap items-end justify-between gap-4">
      <div><p className="text-sm font-semibold text-teal-700">LOCAL COLLABORATIONS</p><h1 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900">{mine ? 'My campaigns' : 'Campaign marketplace'}</h1><p className="mt-2 text-slate-600">{mine ? 'Manage campaigns you have posted.' : 'Find a local campaign that fits your audience.'}</p></div>
      {user.role === 'BUSINESS' && <div className="flex gap-2"><Link to="/campaigns/mine" className="rounded-lg border border-slate-300 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 hover:bg-slate-50">My campaigns</Link><Link to="/campaigns/new" className="rounded-lg bg-teal-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-teal-800">Create campaign</Link></div>}
    </div>
    {!mine && <form onSubmit={submitFilters} className="my-7 grid grid-cols-1 gap-3 rounded-xl border border-slate-200 bg-white p-4 sm:grid-cols-2 lg:grid-cols-6">
      <label className="text-xs font-semibold text-slate-600">Category<input className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal" value={filters.category} onChange={e => setFilters({ ...filters, category: e.target.value })} /></label>
      <label className="text-xs font-semibold text-slate-600">Location<input className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal" value={filters.location} onChange={e => setFilters({ ...filters, location: e.target.value })} /></label>
      <label className="text-xs font-semibold text-slate-600">Min budget<input type="number" min="0" step="0.01" className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal" value={filters.minimumBudget} onChange={e => setFilters({ ...filters, minimumBudget: e.target.value })} /></label>
      <label className="text-xs font-semibold text-slate-600">Max budget<input type="number" min="0" step="0.01" className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm font-normal" value={filters.maximumBudget} onChange={e => setFilters({ ...filters, maximumBudget: e.target.value })} /></label>
      <div className="flex items-end gap-2"><button className="flex-1 rounded-lg bg-teal-700 px-3 py-2 text-sm font-semibold text-white hover:bg-teal-800">Filter</button><button type="button" onClick={() => { setFilters(emptyFilters); setSearchParams({}) }} className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-medium text-slate-700">Clear</button></div>
    </form>}
    {actions.actionError && <p role="alert" className="mb-5 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{actions.actionError}</p>}
    {error && <p role="alert" className="mb-5 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{error}</p>}
    {loading ? <div role="status" className="py-16 text-center text-slate-500">Loading campaigns…</div> : <CampaignGrid campaigns={campaigns} onDelete={actions.remove} onClose={actions.close} />}
    {actions.workingId && <p className="mt-4 text-sm text-slate-500">Updating campaign…</p>}
  </section>
}

export function CampaignDetailsPage() {
  const { id } = useParams()
  const { user } = useAuth()
  const [campaign, setCampaign] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  useEffect(() => {
    let active = true
    api.get(`/campaigns/${id}`).then(({ data }) => { if (active) setCampaign(data) })
      .catch(e => { if (active) setError(errorMessage(e)) }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [id])
  if (loading) return <p role="status" className="mx-auto max-w-4xl px-5 py-16 text-slate-500">Loading campaign…</p>
  if (error) return <section className="mx-auto max-w-4xl px-5 py-14"><p role="alert" className="text-red-700">{error}</p><Link className="mt-4 inline-block text-teal-700" to="/campaigns">Back to campaigns</Link></section>
  const ownCampaign = user.role === 'BUSINESS' && campaign.businessId === user.id
  return <section className="mx-auto max-w-4xl px-5 py-10 sm:px-8 sm:py-14">
    <Link to="/campaigns" className="text-sm font-medium text-teal-700 hover:text-teal-900">← Back to campaigns</Link>
    <article className="mt-5 rounded-xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
      <div className="flex flex-wrap items-start justify-between gap-4"><div><p className="text-sm font-semibold text-teal-700">{campaign.category}</p><h1 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900">{campaign.title}</h1></div><StatusBadge status={campaign.status} /></div>
      <p className="mt-6 whitespace-pre-wrap leading-7 text-slate-700">{campaign.description}</p>
      <dl className="mt-8 grid grid-cols-1 gap-5 border-t border-slate-100 pt-6 sm:grid-cols-2">
        <div><dt className="text-sm text-slate-500">Location</dt><dd className="mt-1 font-medium text-slate-900">{campaign.location}</dd></div>
        <div><dt className="text-sm text-slate-500">Budget</dt><dd className="mt-1 font-medium text-slate-900">{currencyNumber(campaign.budget)}</dd></div>
      </dl>
      {ownCampaign && <Link to={`/campaigns/${campaign.id}/edit`} className="mt-8 inline-block rounded-lg bg-teal-700 px-4 py-2.5 text-sm font-semibold text-white">Edit campaign</Link>}
      {ownCampaign && <CampaignApplicationsPanel campaignId={campaign.id} campaignStatus={campaign.status} />}
    </article>
    {user.role === 'INFLUENCER' && campaign.status === 'OPEN' && <article className="mt-5 rounded-xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8"><CampaignApplyForm campaignId={campaign.id} /></article>}
  </section>
}

const campaignFields = [
  { name: 'title', label: 'Title', required: true, maxLength: 140 },
  { name: 'category', label: 'Category', required: true, maxLength: 100 },
  { name: 'location', label: 'Location', required: true, maxLength: 160 },
  { name: 'budget', label: 'Budget', required: true, type: 'number', min: 0, step: '0.01' },
  { name: 'description', label: 'Description', required: true, type: 'textarea', full: true, maxLength: 4000 },
]

const blankCampaign = { title: '', category: '', location: '', budget: '', description: '' }

export function CampaignFormPage({ editing = false }) {
  const { id } = useParams()
  const navigate = useNavigate()
  const { user } = useAuth()
  const [form, setForm] = useState(blankCampaign)
  const [loading, setLoading] = useState(editing)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [loadError, setLoadError] = useState(false)
  useEffect(() => {
    if (!editing) return
    let active = true
    setError('')
    setLoadError(false)
    api.get(`/campaigns/${id}`).then(({ data }) => {
      if (!active) return
      if (data.businessId !== user.id) {
        setError('You can only edit your own campaigns.')
        setLoadError(true)
      }
      else setForm({ ...data })
    })
      .catch(e => { if (active) { setError(errorMessage(e)); setLoadError(true) } }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [editing, id, user.id])

  async function submit(event) {
    event.preventDefault(); setSaving(true); setError('')
    try {
      const { data } = editing
        ? await api.put(`/campaigns/${id}`, requestBody({ ...form, status: form.status }))
        : await api.post('/campaigns', requestBody(form))
      navigate(`/campaigns/${data.id}`, { replace: true })
    } catch (requestError) { setError(errorMessage(requestError)) }
    finally { setSaving(false) }
  }

  return <section className="mx-auto max-w-4xl px-5 py-10 sm:px-8 sm:py-14">
    <Link to={editing ? '/campaigns/mine' : '/campaigns'} className="text-sm font-medium text-teal-700">← Back to campaigns</Link>
    <h1 className="mt-4 text-3xl font-semibold tracking-tight text-slate-900">{editing ? 'Edit campaign' : 'Create campaign'}</h1>
    <p className="mt-2 text-slate-600">Share the details creators need to decide if it’s a good fit.</p>
    {loading ? <p role="status" className="mt-8 text-slate-500">Loading campaign…</p> : editing && loadError ? <div role="alert" className="mt-7 rounded-xl border border-red-200 bg-red-50 p-5 text-sm text-red-700">{error}<div><Link to="/campaigns/mine" className="mt-3 inline-block font-semibold">Back to my campaigns</Link></div></div> : <form onSubmit={submit} className="mt-7 rounded-xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
      <div className="grid grid-cols-1 gap-x-6 gap-y-5 sm:grid-cols-2">
        {campaignFields.map(field => <label key={field.name} className={`block text-sm font-medium text-slate-700 ${field.full ? 'sm:col-span-2' : ''}`}>
          {field.label}
          {field.type === 'textarea' ? <textarea required={field.required} maxLength={field.maxLength} className="mt-1 min-h-36 w-full rounded-lg border border-slate-300 p-3 outline-none focus:border-teal-700 focus:ring-2 focus:ring-teal-100" value={form[field.name] ?? ''} onChange={e => setForm({ ...form, [field.name]: e.target.value })} /> :
            <input required={field.required} type={field.type || 'text'} min={field.min} max={field.max} step={field.step} maxLength={field.maxLength} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2.5 outline-none focus:border-teal-700 focus:ring-2 focus:ring-teal-100" value={form[field.name] ?? ''} onChange={e => setForm({ ...form, [field.name]: e.target.value })} />}
        </label>)}
      </div>
      {editing && <label className="mt-5 block max-w-sm text-sm font-medium text-slate-700">Status<select className="mt-1 w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5" value={form.status || 'OPEN'} onChange={e => setForm({ ...form, status: e.target.value })}>{Object.entries(statuses).map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></label>}
      {error && <p role="alert" className="mt-5 rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">{error}</p>}
      <button disabled={saving} className="mt-6 rounded-lg bg-teal-700 px-5 py-2.5 font-semibold text-white hover:bg-teal-800 disabled:opacity-60">{saving ? 'Saving…' : editing ? 'Save changes' : 'Create campaign'}</button>
    </form>}
  </section>
}
