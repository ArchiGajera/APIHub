// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { MemoryRouter } from 'react-router-dom'
import { queryClient } from '../api'
import Marketplace, { ApiDetail } from './Marketplace'

afterEach(() => { cleanup(); queryClient.clear(); vi.unstubAllGlobals() })

test('search is sent to the server', async () => {
  const fetch = vi.fn(async (url: string) => ({ ok: true, status: 200, json: async () => url.includes('categories') ? [] : { items: [], total: 0, size: 24 } }))
  vi.stubGlobal('fetch', fetch)
  render(<QueryClientProvider client={queryClient}><MemoryRouter><Marketplace /></MemoryRouter></QueryClientProvider>)
  fireEvent.change(screen.getByLabelText('Search APIs'), { target: { value: 'rain' } })
  await waitFor(() => expect(fetch.mock.calls.some(([u]) => u === '/api/v1/marketplace/apis?q=rain')).toBe(true))
  expect(await screen.findByText(/No APIs match/)).toBeTruthy()
})

test('API detail points callers to X-API-Key and explorer', async () => {
  vi.stubGlobal('fetch', vi.fn(async (url: string) => ({ ok: true, status: 200, json: async () => url.includes('/plans') || url.includes('/documentation') ? [] : {
    api: { id: '1', name: 'Weather', description: 'Forecast data', category: 'Weather', provider: 'Acme' },
    slug: 'weather',
    endpoints: [{ version: 'v1', method: 'GET', path: '/weather/current', description: 'Current reading' }],
  } })))
  render(<QueryClientProvider client={queryClient}><MemoryRouter><ApiDetail /></MemoryRouter></QueryClientProvider>)
  expect(await screen.findByText('X-API-Key')).toBeTruthy()
  expect(screen.queryByText(/Gateway calls aren’t available yet/)).toBeNull()
})
