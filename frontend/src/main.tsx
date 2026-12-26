import { lazy, StrictMode, Suspense } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Routes, Route } from 'react-router-dom'
import '@fontsource/ibm-plex-sans/400.css'
import '@fontsource/ibm-plex-sans/600.css'
import './index.css'
import Landing from './pages/Landing'
import AppShell from './layouts/AppShell'
import { sections } from './components/nav'
import RequireRole from './components/RequireRole'
import type { User } from './session'
import { QueryClientProvider } from '@tanstack/react-query'
import { queryClient } from './api'
import OrganizationSettings from './pages/OrganizationSettings'
import Access from './pages/Access'
const Analytics = lazy(() => import('./pages/Analytics'))
import History from './pages/History'
import Notifications from './pages/Notifications'
import Admin from './pages/Admin'
import Explorer from './pages/Explorer'
import Info, { infoPages } from './pages/Info'
import Empty from './components/Empty'
import Approval from './pages/Approval'
import Marketplace, { ApiDetail } from './pages/Marketplace'
import MyApis from './pages/MyApis'
import AuthForm from './pages/auth/AuthForm'

createRoot(document.getElementById('root')!).render(
  <StrictMode><QueryClientProvider client={queryClient}><BrowserRouter><Suspense fallback={<p role="status" className="p-6">Loading…</p>}><Routes>
    <Route path="/" element={<Landing />} />
    {infoPages.map(p => <Route key={p} path={`/${p}`} element={<Info page={p} />} />)}
    <Route path="/marketplace" element={<Marketplace />} />
    <Route path="/marketplace/apis/:id" element={<ApiDetail />} />
    <Route path="/login" element={<AuthForm key="login" mode="login" />} />
    <Route path="/register" element={<AuthForm key="register" mode="register" />} />
    {sections.map(s => <Route key={s.base} path={s.base} element={<RequireRole role={s.name.toUpperCase() as User['role']}><AppShell section={s} /></RequireRole>}>
      {s.pages.map(([path, label]) => <Route key={path} index={path === ''} path={path || undefined} element={path === 'api-explorer' ? <Explorer /> : path === 'users' || (path === 'subscriptions' && s.name === 'Admin') || path === 'organizations' || path === 'audit-logs' ? <Admin view={path} /> : path === 'notifications' ? <Notifications /> : ['request-history', 'usage-logs'].includes(path) ? <History /> : ['analytics', 'usage', 'gateway-monitoring', ''].includes(path) ? <Analytics scope={s.name.toLowerCase() as 'consumer' | 'provider' | 'admin'} /> : path === 'api-approval' ? <Approval /> : path === 'api-keys' || (path === 'subscriptions' && s.name !== 'Admin') ? <Access /> : path === 'my-apis' ? <MyApis /> : path === 'settings' && s.name !== 'Admin' ? <OrganizationSettings /> : <Empty title={label} />} />)}
    </Route>)}
    <Route path="*" element={<Empty title="Page not found" />} />
  </Routes></Suspense></BrowserRouter></QueryClientProvider></StrictMode>)
