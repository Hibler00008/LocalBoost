import { Link, NavLink, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from './auth/AuthContext'
import ProtectedRoute from './auth/ProtectedRoute'
import { LoginPage, RegisterPage } from './auth/AuthPages'
import ProfilePage from './profile/ProfilePage'
import { CampaignDetailsPage, CampaignFormPage, MarketplacePage } from './campaigns/CampaignPages'
import { MyApplicationsPage } from './applications/ApplicationPages'
import ChatPage from './chat/ChatPage'
import AssistantPage from './assistant/AssistantPage'

function AppLayout() {
  const { user, signOut } = useAuth()
  const links = !user ? [] : user.role === 'INFLUENCER'
    ? [['Campaigns', '/campaigns'], ['Applications', '/applications/mine'], ['Messages', '/messages'], ['AI Assistant', '/assistant'], ['Profile', '/profile']]
    : [['Campaigns', '/campaigns'], ['My Campaigns', '/campaigns/mine'], ['Messages', '/messages'], ['AI Assistant', '/assistant'], ['Profile', '/profile']]
  return <div className="flex min-h-screen flex-col">
    <header className="border-b border-slate-200 bg-white">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-5 py-4 sm:px-8">
        <Link to="/" className="text-xl font-bold tracking-tight text-teal-700">LocalBoost</Link>
        <nav aria-label="Main navigation" className="flex flex-wrap items-center gap-x-5 gap-y-2 text-sm font-medium text-slate-600">
          {links.map(([label, path]) => <NavLink key={path} to={path} className={({ isActive }) => isActive ? 'text-teal-700' : 'hover:text-slate-900'}>{label}</NavLink>)}
          {user ? <button onClick={signOut} className="rounded-lg bg-teal-700 px-4 py-2 text-white hover:bg-teal-800">Sign out</button> : <NavLink to="/login" className="rounded-lg bg-teal-700 px-4 py-2 text-white hover:bg-teal-800">Sign in</NavLink>}
        </nav>
      </div>
    </header>
    <main className="flex-1 bg-slate-50">
      <Routes>
        <Route path="/" element={<Navigate to={user ? (user.role === 'BUSINESS' ? '/campaigns/mine' : '/campaigns') : '/login'} replace />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route element={<ProtectedRoute />}>
          <Route path="/campaigns" element={<MarketplacePage />} />
          <Route path="/campaigns/:id" element={<CampaignDetailsPage />} />
          <Route path="/profile" element={<ProfilePage />} />
          <Route path="/messages" element={<ChatPage />} />
          <Route path="/assistant" element={<AssistantPage />} />
          <Route element={<ProtectedRoute roles={['BUSINESS']} />}>
            <Route path="/campaigns/mine" element={<MarketplacePage mine />} />
            <Route path="/campaigns/new" element={<CampaignFormPage />} />
            <Route path="/campaigns/:id/edit" element={<CampaignFormPage editing />} />
          </Route>
          <Route element={<ProtectedRoute roles={['INFLUENCER']} />}>
            <Route path="/applications/mine" element={<MyApplicationsPage />} />
          </Route>
        </Route>
        <Route path="*" element={<p className="p-8">Page not found. <Link to="/" className="underline">Go home</Link></p>} />
      </Routes>
    </main>
    <footer className="border-t border-slate-200 bg-white">
      <div className="mx-auto flex max-w-6xl flex-col gap-1 px-5 py-6 text-sm text-slate-500 sm:flex-row sm:items-center sm:justify-between sm:px-8">
        <span className="font-semibold text-slate-700">LocalBoost</span><span>Helping local businesses and creators grow together.</span>
      </div>
    </footer>
  </div>
}

export default function App() {
  return <AuthProvider><AppLayout /></AuthProvider>
}
