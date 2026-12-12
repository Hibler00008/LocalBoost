import { useEffect, useRef, useState } from 'react'
import { Client } from '@stomp/stompjs'
import { useAuth } from '../auth/AuthContext'
import api from '../lib/api'

const websocketUrl = () => {
  const apiUrl = new URL(import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api', window.location.origin)
  apiUrl.protocol = apiUrl.protocol === 'https:' ? 'wss:' : 'ws:'
  apiUrl.pathname = '/ws'
  apiUrl.search = ''
  return apiUrl.toString()
}

export default function ChatPage() {
  const { user } = useAuth()
  const [conversations, setConversations] = useState([])
  const [selected, setSelected] = useState(null)
  const [messages, setMessages] = useState([])
  const [content, setContent] = useState('')
  const [loading, setLoading] = useState(true)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState('')
  const bottomRef = useRef(null)
  const selectedRef = useRef(null)

  useEffect(() => { selectedRef.current = selected }, [selected])

  useEffect(() => {
    let active = true
    api.get('/messages/conversations').then(({ data }) => {
      if (!active) return
      setConversations(data)
      setSelected(current => current || data[0] || null)
    }).catch(requestError => {
      if (active) setError(requestError.response?.data?.message || 'Could not load conversations.')
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  useEffect(() => {
    if (!selected) { setMessages([]); return }
    let active = true
    setMessages([])
    const params = user.role === 'BUSINESS' ? { participantId: selected.participantId } : undefined
    api.get(`/messages/campaign/${selected.campaignId}`, { params }).then(({ data }) => {
      if (active) setMessages(data)
    }).catch(requestError => {
      if (active) setError(requestError.response?.data?.message || 'Could not load this conversation.')
    })
    return () => { active = false }
  }, [selected, user.role])

  useEffect(() => {
    const client = new Client({
      brokerURL: websocketUrl(),
      connectHeaders: { Authorization: `Bearer ${localStorage.getItem('localboost_token') || ''}` },
      reconnectDelay: 5000,
      onWebSocketError: () => setError('Live connection interrupted. Reconnecting…'),
      onStompError: () => setError('Live messaging connection failed. Try signing in again.'),
      onConnect: () => {
        client.subscribe('/user/queue/messages', frame => {
          const message = JSON.parse(frame.body)
          const activeConversation = selectedRef.current
          if (!activeConversation || message.campaignId !== activeConversation.campaignId) return
          const otherId = message.senderId === user.id ? message.receiverId : message.senderId
          if (otherId !== activeConversation.participantId) return
          setMessages(current => current.some(item => item.id === message.id) ? current : [...current, message])
        })
        client.subscribe('/user/queue/errors', frame => setError(frame.body || 'Message could not be sent.'))
      },
    })
    client.activate()
    return () => { client.deactivate() }
  }, [user.id])

  useEffect(() => { bottomRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' }) }, [messages])

  async function send(event) {
    event.preventDefault()
    const cleanContent = content.trim()
    if (!selected || !cleanContent || sending) return
    setSending(true)
    setError('')
    try {
      const request = { campaignId: selected.campaignId, receiverId: selected.participantId, content: cleanContent }
      const { data } = await api.post('/messages', request)
      if (selectedRef.current?.campaignId === request.campaignId && selectedRef.current?.participantId === request.receiverId) {
        setMessages(current => current.some(item => item.id === data.id) ? current : [...current, data])
        setContent('')
      }
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Message could not be sent. Please try again.')
    } finally { setSending(false) }
  }

  return <section className="mx-auto max-w-6xl px-4 py-6 sm:px-8 sm:py-10">
    <div className="mb-5"><p className="text-sm font-semibold text-teal-700">LOCALBOOST</p><h1 className="mt-1 text-3xl font-semibold tracking-tight text-slate-900">Messages</h1><p className="mt-2 text-sm text-slate-600">Chat with collaborators on accepted campaigns.</p></div>
    {error && <p role="alert" className="mb-4 rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</p>}
    <div className="grid min-h-[65vh] grid-cols-1 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm md:grid-cols-[280px_minmax(0,1fr)]">
      <aside className={`border-b border-slate-200 md:border-b-0 md:border-r ${selected ? 'max-md:hidden' : ''}`} aria-label="Conversations">
        <div className="border-b border-slate-100 px-4 py-4"><h2 className="font-semibold text-slate-900">Accepted collaborations</h2></div>
        {loading ? <p role="status" className="p-4 text-sm text-slate-500">Loading conversations…</p> : conversations.length === 0 ? <p className="p-4 text-sm text-slate-500">No accepted collaborations yet.</p> : <ul className="max-h-[65vh] overflow-y-auto">{conversations.map((conversation, index) => {
          const active = selected?.campaignId === conversation.campaignId && selected?.participantId === conversation.participantId
          return <li key={`${conversation.campaignId}-${conversation.participantId}-${index}`}><button onClick={() => { setError(''); setSelected(conversation) }} className={`w-full border-b border-slate-100 px-4 py-4 text-left hover:bg-slate-50 ${active ? 'bg-teal-50' : ''}`}><span className="block truncate font-medium text-slate-900">{conversation.participantName}</span><span className="mt-1 block truncate text-xs text-slate-500">{conversation.campaignTitle}</span></button></li>
        })}</ul>}
      </aside>
      <section className={`flex min-h-[65vh] flex-col ${!selected ? 'hidden md:flex' : ''}`} aria-label="Selected conversation">
        {selected ? <>
          <header className="border-b border-slate-100 px-4 py-4 sm:px-6"><button onClick={() => setSelected(null)} className="mb-2 text-sm font-medium text-teal-700 md:hidden">← Conversations</button><h2 className="font-semibold text-slate-900">{selected.participantName}</h2><p className="text-sm text-slate-500">{selected.campaignTitle}</p></header>
          <div className="flex-1 space-y-3 overflow-y-auto bg-slate-50 p-4 sm:p-6">
            {messages.length === 0 ? <p className="py-10 text-center text-sm text-slate-500">No messages yet. Start the conversation.</p> : messages.map(message => <div key={message.id} className={`flex ${message.senderId === user.id ? 'justify-end' : 'justify-start'}`}><article className={`max-w-[85%] rounded-xl px-4 py-3 sm:max-w-[75%] ${message.senderId === user.id ? 'bg-teal-700 text-white' : 'border border-slate-200 bg-white text-slate-800'}`}><p className="whitespace-pre-wrap break-words text-sm">{message.content}</p><time className={`mt-1 block text-right text-[11px] ${message.senderId === user.id ? 'text-teal-100' : 'text-slate-400'}`} dateTime={message.createdAt}>{new Date(message.createdAt).toLocaleString()}</time></article></div>)}
            <div ref={bottomRef} />
          </div>
          <form onSubmit={send} className="flex gap-2 border-t border-slate-100 p-3 sm:p-4"><label className="sr-only" htmlFor="chat-message">Message</label><textarea id="chat-message" rows="1" maxLength="4000" value={content} onChange={event => setContent(event.target.value)} placeholder="Write a message…" className="max-h-32 min-h-11 flex-1 resize-y rounded-lg border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-teal-700 focus:ring-2 focus:ring-teal-100" /><button disabled={sending || !content.trim()} className="self-end rounded-lg bg-teal-700 px-4 py-2.5 text-sm font-semibold text-white hover:bg-teal-800 disabled:opacity-50">{sending ? 'Sending…' : 'Send'}</button></form>
        </> : <div className="flex flex-1 items-center justify-center p-8 text-center text-sm text-slate-500">Select an accepted collaboration to view messages.</div>}
      </section>
    </div>
  </section>
}
