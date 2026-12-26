// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { MemoryRouter } from 'react-router-dom'
import { queryClient } from '../api'
import Marketplace from './Marketplace'

afterEach(() => { cleanup(); queryClient.clear(); vi.unstubAllGlobals() })

test('search is sent to the server', async () => {
  const fetch = vi.fn(async (url: string) => ({ ok: true, status: 200, json: async () => url.includes('categories') ? [] : { items: [], total: 0, size: 24 } }))
  vi.stubGlobal('fetch', fetch)
  render(<QueryClientProvider client={queryClient}><MemoryRouter><Marketplace /></MemoryRouter></QueryClientProvider>)
  fireEvent.change(screen.getByLabelText('Search APIs'), { target: { value: 'rain' } })
  await waitFor(() => expect(fetch.mock.calls.some(([u]) => u === '/api/v1/marketplace/apis?q=rain')).toBe(true))
  expect(await screen.findByText(/No APIs match/)).toBeTruthy()
})
