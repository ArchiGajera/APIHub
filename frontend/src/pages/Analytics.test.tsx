// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { queryClient } from '../api'
import Analytics from './Analytics'

afterEach(() => { cleanup(); queryClient.clear(); vi.unstubAllGlobals() })

test('shows empty state and applies the date filter', async () => {
  const data = { total: 0, failed: 0, avgMs: 0, subscriptions: 0, monthlyCents: 0, daily: [], endpoints: [], recent: [], quotas: [], subscribers: 0, plans: [], platform: { users: 7, providers: 2, consumers: 4, publishedApis: 0, categories: [] } }
  const fetch = vi.fn(async (_url: string) => ({ ok: true, status: 200, json: async () => data }))
  vi.stubGlobal('fetch', fetch)
  render(<QueryClientProvider client={queryClient}><Analytics scope="provider" /></QueryClientProvider>)
  expect(await screen.findByText('No gateway requests in this period.')).toBeTruthy()
  expect(screen.getByText('Published APIs by category')).toBeTruthy()
  fireEvent.change(screen.getByLabelText('Date range'), { target: { value: '7' } })
  await waitFor(() => expect(fetch.mock.calls.some(([u]) => u === '/api/v1/analytics/provider?days=7')).toBe(true))
})
