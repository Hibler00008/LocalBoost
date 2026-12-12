import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from './AuthContext'

function roleHome(user) {
  return user.role === 'BUSINESS' ? '/campaigns/mine' : '/applications/mine'
}

function messageFrom(error) {
  const data = error.response?.data
  if (data?.errors) return Object.values(data.errors).join(' ')
  return data?.message || 'Something went wrong. Please try again.'
}

const inputClass = 'mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2.5 text-slate-900 outline-none focus:border-teal-700 focus:ring-2 focus:ring-teal-100'

function AuthFrame({ title, subtitle, children, prompt, promptLink, promptLabel }) {
  return <section className="mx-auto flex min-h-[65vh] max-w-5xl items-center justify-center px-5 py-12">
    <div className="w-full max-w-md rounded-xl border border-slate-200 bg-white p-6 shadow-sm sm:p-8">
      <p className="text-sm font-semibold text-teal-700">LOCALBOOST</p>
      <h1 className="mt-2 text-2xl font-semibold tracking-tight text-slate-900">{title}</h1>
      <p className="mt-2 text-sm leading-6 text-slate-600">{subtitle}</p>
      {children}
      <p className="mt-6 text-center text-sm text-slate-600">{prompt} <Link className="font-semibold text-teal-700 hover:text-teal-900" to={promptLink}>{promptLabel}</Link></p>
    </div>
  </section>
}

export function LoginPage() {
  const { user, signIn } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [form, setForm] = useState({ email: '', password: '' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  if (user) return <Navigate to={roleHome(user)} replace />

  async function submit(event) {
    event.preventDefault(); setError(''); setBusy(true)
    try {
      const loggedInUser = await signIn(form)
      navigate(location.state?.from?.pathname || roleHome(loggedInUser), { replace: true })
    } catch (requestError) { setError(messageFrom(requestError)) }
    finally { setBusy(false) }
  }

  return <AuthFrame title="Sign in" subtitle="Sign in to continue to your LocalBoost account." prompt="New to LocalBoost?" promptLink="/register" promptLabel="Create an account">
    <form className="mt-6 space-y-4" onSubmit={submit}>
      <label className="block text-sm font-medium text-slate-700">Email<input className={inputClass} type="email" autoComplete="email" required value={form.email} onChange={e => setForm({ ...form, email: e.target.value })} /></label>
      <label className="block text-sm font-medium text-slate-700">Password<input className={inputClass} type="password" autoComplete="current-password" required value={form.password} onChange={e => setForm({ ...form, password: e.target.value })} /></label>
      {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
      <button disabled={busy} className="w-full rounded-lg bg-teal-700 px-4 py-2.5 font-semibold text-white hover:bg-teal-800 disabled:opacity-60">{busy ? 'Signing in…' : 'Sign in'}</button>
    </form>
  </AuthFrame>
}

export function RegisterPage() {
  const { user, signUp } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ name: '', email: '', password: '', role: 'BUSINESS' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  if (user) return <Navigate to={roleHome(user)} replace />

  async function submit(event) {
    event.preventDefault(); setError('')
    if (form.name.trim().length < 2) return setError('Name must be at least 2 characters.')
    if (form.password.length < 8) return setError('Password must be at least 8 characters.')
    setBusy(true)
    try {
      const registeredUser = await signUp({ ...form, name: form.name.trim() })
      navigate(roleHome(registeredUser), { replace: true })
    } catch (requestError) { setError(messageFrom(requestError)) }
    finally { setBusy(false) }
  }

  return <AuthFrame title="Create your account" subtitle="Choose how you’ll use LocalBoost to get started." prompt="Already have an account?" promptLink="/login" promptLabel="Sign in">
    <form className="mt-6 space-y-4" onSubmit={submit}>
      <label className="block text-sm font-medium text-slate-700">Name<input className={inputClass} type="text" autoComplete="name" minLength={2} maxLength={100} required value={form.name} onChange={e => setForm({ ...form, name: e.target.value })} /></label>
      <label className="block text-sm font-medium text-slate-700">Email<input className={inputClass} type="email" autoComplete="email" required value={form.email} onChange={e => setForm({ ...form, email: e.target.value })} /></label>
      <label className="block text-sm font-medium text-slate-700">Password<input className={inputClass} type="password" autoComplete="new-password" minLength={8} required value={form.password} onChange={e => setForm({ ...form, password: e.target.value })} /><span className="mt-1 block text-xs font-normal text-slate-500">Use at least 8 characters.</span></label>
      <fieldset><legend className="mb-2 text-sm font-medium text-slate-700">I am a</legend><div className="grid grid-cols-2 gap-3">
        {[['BUSINESS', 'Business'], ['INFLUENCER', 'Influencer']].map(([value, label]) => <label key={value} className={`cursor-pointer rounded-lg border px-3 py-2.5 text-center text-sm font-medium ${form.role === value ? 'border-teal-700 bg-teal-50 text-teal-800' : 'border-slate-300 text-slate-700'}`}><input className="sr-only" type="radio" name="role" value={value} checked={form.role === value} onChange={e => setForm({ ...form, role: e.target.value })} />{label}</label>)}
      </div></fieldset>
      {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
      <button disabled={busy} className="w-full rounded-lg bg-teal-700 px-4 py-2.5 font-semibold text-white hover:bg-teal-800 disabled:opacity-60">{busy ? 'Creating account…' : 'Create account'}</button>
    </form>
  </AuthFrame>
}
