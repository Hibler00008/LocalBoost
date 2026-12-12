import { useEffect, useState } from 'react'
import api from '../lib/api'
import { useAuth } from '../auth/AuthContext'

const businessFields = [
  { name: 'businessName', label: 'Business name', required: true, maxLength: 120 },
  { name: 'category', label: 'Category', required: true, maxLength: 100 },
  { name: 'description', label: 'Description', type: 'textarea', full: true, maxLength: 2000 },
  { name: 'location', label: 'Location', required: true, maxLength: 160 },
]

const influencerFields = [
  { name: 'bio', label: 'Bio', type: 'textarea', full: true, maxLength: 2000 },
  { name: 'niche', label: 'Niche', required: true, maxLength: 120 },
  { name: 'location', label: 'Location', required: true, maxLength: 160 },
  { name: 'followers', label: 'Followers', type: 'number', min: 0, step: 1 },
  { name: 'socialMediaUrl', label: 'Social media URL', type: 'url', full: true, maxLength: 500, placeholder: 'https://…' },
]

const formClass = 'block w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-slate-900 outline-none focus:border-teal-700 focus:ring-2 focus:ring-teal-100'

function initialValues(fields) {
  return Object.fromEntries(fields.map(({ name }) => [name, '']))
}

export default function ProfilePage() {
  const { user } = useAuth()
  const isBusiness = user.role === 'BUSINESS'
  const endpoint = isBusiness ? '/profiles/business' : '/profiles/influencer'
  const fields = isBusiness ? businessFields : influencerFields
  const [form, setForm] = useState(() => initialValues(fields))
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    api.get(endpoint)
      .then(({ data }) => {
        if (active) setForm(current => ({ ...current, ...Object.fromEntries(fields.map(({ name }) => [name, data[name] ?? ''])) }))
      })
      .catch(requestError => {
        if (active && requestError.response?.status !== 404) {
          setError(requestError.response?.data?.message || 'Could not load your profile. Please try again.')
        }
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [endpoint, user.id])

  function updateField(name, value) {
    setForm(current => ({ ...current, [name]: value }))
    setSuccess('')
  }

  async function save(event) {
    event.preventDefault()
    setSaving(true)
    setError('')
    setSuccess('')
    const payload = Object.fromEntries(fields.map(({ name, type }) => {
      const value = form[name]
      return [name, type === 'number' ? (value === '' ? null : Number(value)) : (value === '' ? null : value)]
    }))
    try {
      const { data } = await api.put(endpoint, payload)
      setForm(current => ({ ...current, ...Object.fromEntries(fields.map(({ name }) => [name, data[name] ?? ''])) }))
      setSuccess('Your profile has been saved.')
    } catch (requestError) {
      const details = requestError.response?.data?.errors
      setError(details ? Object.values(details).join(' ') : requestError.response?.data?.message || 'Could not save your profile. Please try again.')
    } finally {
      setSaving(false)
    }
  }

  return <section className="mx-auto max-w-4xl px-5 py-10 sm:px-8 sm:py-14">
    <p className="text-sm font-semibold text-teal-700">YOUR ACCOUNT</p>
    <h1 className="mt-2 text-3xl font-semibold tracking-tight text-slate-900">{isBusiness ? 'Business profile' : 'Influencer profile'}</h1>
    <p className="mt-3 text-slate-600">Keep your details up to date so the right collaborations can find you.</p>
    {loading ? <div role="status" className="mt-8 rounded-xl border border-slate-200 bg-white p-6 text-slate-600">Loading your profile…</div> :
      <form onSubmit={save} className="mt-8 rounded-xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
        <div className="grid grid-cols-1 gap-x-6 gap-y-5 sm:grid-cols-2">
          {fields.map(field => <label key={field.name} className={`block text-sm font-medium text-slate-700 ${field.full ? 'sm:col-span-2' : ''}`}>
            {field.label}{field.required && <span className="ml-1 text-red-600" aria-hidden="true">*</span>}
            {field.type === 'textarea' ? <textarea className={`${formClass} mt-1 min-h-28 resize-y`} required={field.required} maxLength={field.maxLength} value={form[field.name] ?? ''} onChange={event => updateField(field.name, event.target.value)} /> :
              <input className={`${formClass} mt-1`} type={field.type || 'text'} required={field.required} maxLength={field.maxLength} min={field.min} max={field.max} step={field.step} placeholder={field.placeholder} value={form[field.name] ?? ''} onChange={event => updateField(field.name, event.target.value)} />}
          </label>)}
        </div>
        {error && <p role="alert" className="mt-5 rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">{error}</p>}
        {success && <p role="status" className="mt-5 rounded-lg bg-teal-50 px-3 py-2 text-sm text-teal-800">{success}</p>}
        <button type="submit" disabled={saving} className="mt-6 rounded-lg bg-teal-700 px-5 py-2.5 font-semibold text-white hover:bg-teal-800 disabled:cursor-wait disabled:opacity-60">{saving ? 'Saving…' : 'Save profile'}</button>
      </form>}
  </section>
}
