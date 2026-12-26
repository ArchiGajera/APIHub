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
