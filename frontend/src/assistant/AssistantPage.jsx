import { useEffect, useRef, useState } from 'react'
import api from '../lib/api'

export default function AssistantPage() {
  const [message, setMessage] = useState('')
  const [messages, setMessages] = useState([])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const controller = useRef(null)
  useEffect(() => () => controller.current?.abort(), [])

  async function submit(event) {
    event.preventDefault()
    const question = message.trim()
    if (!question || busy) return
    setBusy(true)
    setError('')
    controller.current = new AbortController()
    try {
      const { data } = await api.post('/assistant', { message: question }, { signal: controller.current.signal })
      setMessages(current => [...current, { question, reply: data.reply }])
      setMessage('')
    } catch (failure) {
      if (failure.name !== 'AbortError') setError(failure.response?.data?.message || 'Could not reach the assistant. Please try again.')
    } finally { setBusy(false) }
  }

  return <section className="mx-auto max-w-3xl px-5 py-10">
    <h1 className="text-3xl font-semibold">AI Assistant</h1>
    <p className="mt-3 text-slate-600">Get help writing campaign descriptions, proposals, and promotional ideas.</p>
    <p className="mt-2 text-sm text-slate-500">Each question is answered independently by Google Gemini. Your question is sent to Google; include only details you want to share. Answers can be inaccurate.</p>
    <div aria-live="polite" className="mt-6 space-y-4">
      {messages.map((item, index) => <article key={index} className="rounded-xl border border-slate-200 bg-white p-5">
        <p className="font-medium whitespace-pre-wrap break-words">{item.question}</p>
        <p className="mt-4 whitespace-pre-wrap break-words text-slate-700">{item.reply}</p>
      </article>)}
      {busy && <p role="status">Thinking…</p>}
    </div>
    <form onSubmit={submit} className="mt-6 space-y-3">
      <label htmlFor="assistant-message" className="block font-medium">Your question</label>
      <textarea id="assistant-message" required maxLength={4000} rows={4} value={message} onChange={e => setMessage(e.target.value)} className="w-full rounded-lg border border-slate-300 p-3" placeholder="Help me write a campaign for a local café…" />
      {error && <p role="alert" className="text-red-700">{error}</p>}
      <button disabled={busy || !message.trim()} className="rounded-lg bg-teal-700 px-5 py-2.5 font-semibold text-white disabled:opacity-50">{busy ? 'Waiting…' : 'Ask assistant'}</button>
    </form>
  </section>
}
