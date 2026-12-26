// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { MemoryRouter } from 'react-router-dom'
import { queryClient } from '../api'
import { setSession } from '../session'
import Info, { infoPages } from './Info'
import Profile from './Profile'

afterEach(() => { cleanup(); queryClient.clear(); vi.unstubAllGlobals() })

test.each(infoPages)('%s page renders', page => {
  render(<MemoryRouter><Info page={page} /></MemoryRouter>)
  expect(screen.getByRole('heading', { level: 1 }).textContent!.toLowerCase()).toBe(page)
})
test('profile shows the signed-in user and updates display name', async () => {
  const fetch = vi.fn(async (_url: string, _init?: RequestInit) => ({
    ok: true, status: 200,
    json: async () => ({ id: '1', name: 'Asha Patel', email: 'asha@example.com', role: 'PROVIDER' }),
  }))
  vi.stubGlobal('fetch', fetch)
  setSession({ accessToken: 't', user: { id: '1', name: 'Asha', email: 'asha@example.com', role: 'PROVIDER' } })
  render(<QueryClientProvider client={queryClient}><Profile /></QueryClientProvider>)
  expect(screen.getByText('asha@example.com')).toBeTruthy()
  fireEvent.change(screen.getByLabelText('Display name'), { target: { value: 'Asha Patel' } })
  fireEvent.click(screen.getByRole('button', { name: 'Save name' }))
  await waitFor(() => expect(fetch.mock.calls.some(([u, i]) => u === '/api/v1/auth/me' && i?.method === 'PATCH' && i?.body === '{"name":"Asha Patel"}')).toBe(true))
  expect(await screen.findByText('Profile updated.')).toBeTruthy()
})
test('profile submits password change', async () => {
  const fetch = vi.fn(async (_url: string, _init?: RequestInit) => ({ ok: true, status: 204, json: async () => undefined }))
  vi.stubGlobal('fetch', fetch)
  setSession({ accessToken: 't', user: { id: '1', name: 'Asha', email: 'asha@example.com', role: 'PROVIDER' } })
  render(<QueryClientProvider client={queryClient}><Profile /></QueryClientProvider>)
  fireEvent.change(screen.getByLabelText('Current password'), { target: { value: 'old-password' } })
  fireEvent.change(screen.getByLabelText('New password'), { target: { value: 'new-strong-password' } })
  fireEvent.click(screen.getByRole('button', { name: 'Update password' }))
  await waitFor(() => expect(fetch.mock.calls.some(([u, i]) => u === '/api/v1/auth/password' && i?.method === 'POST')).toBe(true))
  expect(await screen.findByText(/Password updated/)).toBeTruthy()
})
