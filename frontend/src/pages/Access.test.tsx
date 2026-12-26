// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { queryClient } from '../api'
import Access from './Access'

afterEach(() => { cleanup(); queryClient.clear(); vi.unstubAllGlobals() })

test('new key is shown once', async () => {
  vi.stubGlobal('fetch', vi.fn(async (url: string, init?: RequestInit) => ({ ok: true, status: 200, json: async () =>
    init?.method === 'POST' ? { key: 'ah_live_secret' } : url.endsWith('/subscriptions') ? [{ id: 's', status: 'ACTIVE', api: 'W', plan: 'Free', organization: 'A' }] : [] })))
  render(<QueryClientProvider client={queryClient}><Access /></QueryClientProvider>)
  fireEvent.click(await screen.findByRole('button', { name: 'Create key' }))
  expect(await screen.findByText('ah_live_secret')).toBeTruthy()
  fireEvent.click(screen.getByRole('button', { name: 'I’ve saved it' }))
  expect(screen.queryByText('ah_live_secret')).toBeNull()
})

test('sends optional expiry date and displays expired status', async () => {
  const fetch = vi.fn(async (url: string, init?: RequestInit) => ({ ok: true, status: 200, json: async () =>
    init?.method === 'POST' ? { key: 'ah_live_exp' }
      : url.endsWith('/subscriptions') ? [{ id: 's', status: 'ACTIVE', api: 'W', plan: 'Free', organization: 'A' }]
      : url.endsWith('/api-keys') ? [{ id: 'k1', prefix: 'ah_live_1234', api: 'W', revoked: false, expiresAt: '2020-01-01T00:00:00Z', lastUsedAt: null }]
      : [] }))
  vi.stubGlobal('fetch', fetch)
  render(<QueryClientProvider client={queryClient}><Access /></QueryClientProvider>)
  expect(await screen.findByText('Expired')).toBeTruthy()
  fireEvent.change(screen.getByLabelText('Optional key expiry date'), { target: { value: '2027-06-01' } })
  fireEvent.click(screen.getByRole('button', { name: 'Create key' }))
  expect(await screen.findByText('ah_live_exp')).toBeTruthy()
  expect(fetch.mock.calls.some(([u, i]) => u === '/api/v1/api-keys' && i?.method === 'POST' && i?.body === '{"subscriptionId":"s","expiresAt":"2027-06-01T23:59:59Z"}')).toBe(true)
})
