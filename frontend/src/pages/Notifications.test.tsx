// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { queryClient } from '../api'
import Notifications from './Notifications'

afterEach(() => { cleanup(); queryClient.clear(); vi.unstubAllGlobals() })

test('marks a notification read', async () => {
  const fetch = vi.fn(async (_url: string, _init?: RequestInit) => ({ ok: true, status: 200, json: async () => [{ id: 3, message: 'API key created', at: '2026-12-25T10:00:00Z', read: false }] }))
  vi.stubGlobal('fetch', fetch)
  render(<QueryClientProvider client={queryClient}><Notifications /></QueryClientProvider>)
  fireEvent.click(await screen.findByRole('button', { name: 'Mark read' }))
  await waitFor(() => expect(fetch.mock.calls.some(([u, i]) => u === '/api/v1/notifications/3/read' && i?.method === 'PATCH')).toBe(true))
})
