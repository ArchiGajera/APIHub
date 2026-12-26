// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { queryClient } from '../api'
import OrganizationSettings from './OrganizationSettings'

afterEach(() => { cleanup(); queryClient.clear(); vi.unstubAllGlobals() })
const reply = (data: unknown) => ({ ok: true, status: 200, json: async () => data })
const show = (role: string) => {
  vi.stubGlobal('fetch', vi.fn(async (url: string) => reply(url.endsWith('/organizations')
    ? [{ id: '1', name: 'Acme', role }]
    : { id: '1', name: 'Acme', role, members: [{ id: 'u', name: 'Asha', email: 'asha@example.com', role: 'OWNER' }] })))
  render(<QueryClientProvider client={queryClient}><OrganizationSettings /></QueryClientProvider>)
}

test('owner can manage members', async () => {
  show('OWNER')
  expect(await screen.findByText('asha@example.com')).toBeTruthy()
  expect(screen.getByRole('button', { name: 'Add member' })).toBeTruthy()
})
test('member cannot', async () => {
  show('MEMBER')
  expect(await screen.findByText('asha@example.com')).toBeTruthy()
  expect(screen.queryByRole('button', { name: 'Add member' })).toBeNull()
})
