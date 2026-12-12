import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../lib/api'

const money = value => Number(value || 0).toLocaleString(undefined, { maximumFractionDigits: 2 })
const statuses = { PENDING: 'Pending', ACCEPTED: 'Accepted', REJECTED: 'Rejected' }

function errorMessage(error) {
  const data = error.response?.data
  if (data?.errors) return Object.values(data.errors).join(' ')
  return data?.message || 'Something went wrong. Please try again.'
}

function AppStatus({ status }) {
  const style = status === 'ACCEPTED' ? 'bg-teal-50 text-teal-800' : status === 'REJECTED' ? 'bg-red-50 text-red-800' : 'bg-amber-50 text-amber-800'
  return <span className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ${style}`}>{statuses[status] || status}</span>
}


export function CampaignApplyForm({ campaignId }) {
  const [proposal, setProposal] = useState('')
  const [offeredPrice, setOfferedPrice] = useState('')
  const [checking, setChecking] = useState(true)
  const [applied, setApplied] = useState(false)
  const [formOpen, setFormOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState(false)

  useEffect(() => {
    let active = true
    api.get('/influencers/applications').then(({ data }) => {
      if (active) setApplied(data.some(application => application.campaignId === campaignId))
    }).catch(() => {}).finally(() => { if (active) setChecking(false) })
    return () => { active = false }
  }, [campaignId])

  async function submit(event) {
    event.preventDefault(); setError(''); setSaving(true)
    try {
      await api.post(`/campaigns/${campaignId}/applications`, { proposal, offeredPrice: Number(offeredPrice) })
      setApplied(true)
      setSuccess(true)
    } catch (requestError) { setError(errorMessage(requestError)) }
    finally { setSaving(false) }
  }

  return <section className="mt-8 border-t border-slate-100 pt-7">
    <div className="flex flex-wrap items-center justify-between gap-3">
      <h2 className="text-xl font-semibold text-slate-900">Apply to this campaign</h2>
      {!applied && <button type="button" disabled={checking} onClick={() => setFormOpen(open => !open)} aria-expanded={formOpen} className="rounded-lg bg-teal-700 px-4 py-2 text-sm font-semibold text-white hover:bg-teal-800 disabled:opacity-60">{checking ? 'Checking…' : formOpen ? 'Cancel' : 'Apply'}</button>}
    </div>
    {checking ? <p role="status" className="mt-3 text-sm text-slate-500">Checking your applications…</p> : applied ? <div className="mt-4 rounded-lg bg-teal-50 p-4 text-sm text-teal-900">{success ? 'Your application was submitted.' : 'You have already applied to this campaign.'} <Link className="ml-1 font-semibold underline" to="/applications/mine">View my applications</Link></div> : formOpen &&
      <form onSubmit={submit} className="mt-4 max-w-2xl space-y-4">
        <label className="block text-sm font-medium text-slate-700">Proposal<textarea required maxLength={3000} value={proposal} onChange={e => setProposal(e.target.value)} className="mt-1 min-h-28 w-full rounded-lg border border-slate-300 p-3 outline-none focus:border-teal-700 focus:ring-2 focus:ring-teal-100" placeholder="Tell the business how you would promote this campaign." /></label>
        <label className="block text-sm font-medium text-slate-700">Your offered price<input required type="number" min="0" step="0.01" value={offeredPrice} onChange={e => setOfferedPrice(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2.5 outline-none focus:border-teal-700 focus:ring-2 focus:ring-teal-100" /></label>
        {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
        <button disabled={saving} className="rounded-lg bg-teal-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-teal-800 disabled:opacity-60">{saving ? 'Submitting…' : 'Submit application'}</button>
      </form>}
  </section>
}

export function CampaignApplicationsPanel({ campaignId, campaignStatus }) {
  const [applications, setApplications] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [busyId, setBusyId] = useState('')
  const [notice, setNotice] = useState('')

  async function load() {
    setLoading(true); setError('')
    try { const { data } = await api.get(`/campaigns/${campaignId}/applications`); setApplications(data) }
    catch (requestError) { setError(errorMessage(requestError)) }
    finally { setLoading(false) }
  }
  useEffect(() => { load() }, [campaignId])

  async function decide(application, decision) {
    setBusyId(application.id); setError(''); setNotice('')
    try {
      await api.put(`/applications/${application.id}/${decision}`)
      setNotice(`Application ${decision === 'accept' ? 'accepted' : 'rejected'}.`)
      await load()
    } catch (requestError) { setError(errorMessage(requestError)) }
    finally { setBusyId('') }
  }

  return <section className="mt-8 border-t border-slate-100 pt-7">
    <div className="flex flex-wrap items-center justify-between gap-3"><div><h2 className="text-xl font-semibold text-slate-900">Applications</h2><p className="mt-1 text-sm text-slate-500">Review creator proposals for this campaign.</p></div><span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-600">{applications.length}</span></div>
    {notice && <p role="status" className="mt-4 text-sm text-teal-800">{notice}</p>}
    {error && <p role="alert" className="mt-4 text-sm text-red-700">{error}</p>}
    {loading ? <p role="status" className="mt-4 text-sm text-slate-500">Loading applications…</p> : !applications.length ? <p className="mt-4 rounded-lg bg-slate-50 p-4 text-sm text-slate-600">No applications yet.</p> :
      <div className="mt-4 space-y-4">{applications.map(application => <article key={application.id} className="rounded-lg border border-slate-200 p-4 sm:p-5">
        <div className="flex flex-wrap items-start justify-between gap-3"><div><h3 className="font-semibold text-slate-900">{application.influencer?.name || 'Influencer'}</h3><p className="mt-1 text-sm text-slate-600">{application.influencer?.niche || 'Niche not set'} · {application.influencer?.location || 'Location not set'}</p></div><div className="flex items-center gap-2"><AppStatus status={application.status} /></div></div>
        <div className="mt-4 grid grid-cols-2 gap-3 text-sm sm:grid-cols-4"><p><span className="text-slate-500">Followers</span><br /><span className="font-medium text-slate-800">{application.influencer?.followers?.toLocaleString?.() ?? '—'}</span></p><p><span className="text-slate-500">Offered price</span><br /><span className="font-medium text-slate-800">{money(application.offeredPrice)}</span></p>{application.influencer?.socialMediaUrl && <p><span className="text-slate-500">Social profile</span><br /><a className="font-medium text-teal-700 underline" href={application.influencer.socialMediaUrl} target="_blank" rel="noreferrer">Open profile</a></p>}</div>
        <p className="mt-4 whitespace-pre-wrap text-sm leading-6 text-slate-700">{application.proposal}</p>
        {application.status === 'PENDING' && <div className="mt-4 flex gap-2"><button disabled={busyId === application.id || campaignStatus !== 'OPEN'} onClick={() => decide(application, 'accept')} className="rounded-lg bg-teal-700 px-3 py-2 text-sm font-semibold text-white disabled:opacity-50">{busyId === application.id ? 'Saving…' : 'Accept'}</button><button disabled={busyId === application.id} onClick={() => decide(application, 'reject')} className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold text-slate-700 disabled:opacity-50">Reject</button></div>}
      </article>)}</div>}
  </section>
}

export function MyApplicationsPage() {
  const [applications, setApplications] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  useEffect(() => {
    api.get('/influencers/applications').then(({ data }) => setApplications(data))
      .catch(requestError => setError(errorMessage(requestError))).finally(() => setLoading(false))
  }, [])

  return <section className="mx-auto max-w-5xl px-5 py-10 sm:px-8 sm:py-14">
    <p className="text-sm font-semibold text-teal-700">YOUR ACTIVITY</p><h1 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900">My applications</h1><p className="mt-2 text-slate-600">Track your proposals and responses from businesses.</p>
    {error && <p role="alert" className="mt-6 rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</p>}
    {loading ? <p role="status" className="py-14 text-center text-slate-500">Loading applications…</p> : !applications.length ? <p className="mt-7 rounded-xl border border-dashed border-slate-300 bg-white p-10 text-center text-slate-600">You have not applied to any campaigns yet. <Link to="/campaigns" className="font-semibold text-teal-700">Explore campaigns</Link></p> :
      <div className="mt-7 space-y-4">{applications.map(application => <article key={application.id} className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
        <div className="flex flex-wrap items-start justify-between gap-3"><div><p className="text-xs font-semibold uppercase tracking-wide text-teal-700">{application.campaignCategory || 'Campaign'}</p><h2 className="mt-1 text-lg font-semibold text-slate-900">{application.campaignTitle || 'Campaign unavailable'}</h2><p className="mt-1 text-sm text-slate-500">{application.campaignLocation || ''}{application.campaignBudget != null ? ` · Budget ${money(application.campaignBudget)}` : ''}</p></div><AppStatus status={application.status} /></div>
        <p className="mt-4 whitespace-pre-wrap text-sm leading-6 text-slate-700">{application.proposal}</p>
        <div className="mt-4 flex flex-wrap items-center gap-x-5 gap-y-2 text-sm text-slate-600"><span>Your offer: <strong className="text-slate-800">{money(application.offeredPrice)}</strong></span></div>
        <Link to={`/campaigns/${application.campaignId}`} className="mt-4 inline-block text-sm font-semibold text-teal-700 hover:text-teal-900">View campaign</Link>
      </article>)}</div>}
  </section>
}
