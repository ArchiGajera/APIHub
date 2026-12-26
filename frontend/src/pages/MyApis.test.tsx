// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { queryClient } from '../api'
import MyApis from './MyApis'

afterEach(() => { cleanup(); queryClient.clear(); vi.unstubAllGlobals() })

test('submits a draft for review', async () => {
  const data: Record<string, unknown> = {
    '/api/v1/apis': [{ id: '1', categoryId: 1, name: 'Weather', description: 'd', slug: 'weather', status: 'DRAFT' }],
    '/api/v1/marketplace/categories': [{ id: 1, name: 'Weather data' }],
    '/api/v1/organizations': [{ id: 'o', name: 'Acme' }],
  }
  const fetch = vi.fn(async (url: string, _init?: RequestInit) => ({ ok: true, status: 200, json: async () => data[url] ?? [] }))
  vi.stubGlobal('fetch', fetch)
  render(<QueryClientProvider client={queryClient}><MyApis /></QueryClientProvider>)
  fireEvent.click(await screen.findByRole('button', { name: 'Manage' }))
  fireEvent.click(screen.getByRole('button', { name: 'Submit for review' }))
  await waitFor(() => expect(fetch.mock.calls.some(([u, i]) => u === '/api/v1/apis/1/publish' && i?.method === 'POST')).toBe(true))
})
