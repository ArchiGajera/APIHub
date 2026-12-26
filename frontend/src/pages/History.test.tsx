// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { queryClient } from '../api'
import History from './History'

afterEach(() => { cleanup(); queryClient.clear(); vi.unstubAllGlobals() })

test('next page is requested', async () => {
  const row = { id: 1, at: '2026-12-25T10:00:00Z', api: 'W', method: 'GET', path: '/w', status: 200, ms: 5, total: 25 }
  const fetch = vi.fn(async (_url: string) => ({ ok: true, status: 200, json: async () => [row] }))
  vi.stubGlobal('fetch', fetch)
  render(<QueryClientProvider client={queryClient}><History /></QueryClientProvider>)
  fireEvent.click(await screen.findByRole('button', { name: 'Next' }))
  await waitFor(() => expect(fetch.mock.calls.some(([u]) => u === '/api/v1/analytics/usage?page=1')).toBe(true))
})
