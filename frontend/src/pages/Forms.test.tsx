// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { MemoryRouter } from 'react-router-dom'
import { queryClient } from '../api'
import { setSession } from '../session'
import MyApis from './MyApis'
import Plans from './Plans'

afterEach(() => { cleanup(); queryClient.clear(); vi.unstubAllGlobals() })

const server = (data: Record<string, unknown>) => {
  const fetch = vi.fn(async (url: string, _init?: RequestInit) => ({ ok: true, status: 200, json: async () => data[url] ?? [] }))
  vi.stubGlobal('fetch', fetch)
  return fetch
}
const show = (node: React.ReactNode) => render(<QueryClientProvider client={queryClient}><MemoryRouter>{node}</MemoryRouter></QueryClientProvider>)
const posted = (fetch: ReturnType<typeof server>, url: string) => fetch.mock.calls.find(([u, i]) => u === url && i?.method === 'POST')?.[1]?.body

const provider = {
  '/api/v1/apis': [{ id: '1', categoryId: 1, name: 'W', description: 'd', slug: 'w', status: 'DRAFT' }],
  '/api/v1/marketplace/categories': [{ id: 1, name: 'Weather' }],
  '/api/v1/organizations': [{ id: 'o', name: 'Acme' }],
  '/api/v1/apis/1/versions': [{ id: 'v', version: 'v1', baseUrl: 'https://example.com' }],
}
const upload = async (file: File) => {
  show(<MyApis />)
  fireEvent.click(await screen.findByRole('button', { name: 'Manage' }))
  fireEvent.change(await screen.findByLabelText('Import OpenAPI 3 file'), { target: { files: [file] } })
}

test('uploads the OpenAPI file text', async () => {
  const fetch = server(provider)
  const file = new File(['openapi'], 'a.yaml')
  file.text = async () => 'openapi: 3.0.3'
  await upload(file)
  await waitFor(() => expect(posted(fetch, '/api/v1/apis/1/versions/v/openapi')).toBe('{"spec":"openapi: 3.0.3"}'))
})
test('refuses a large file without sending it', async () => {
  const fetch = server(provider)
  await upload(new File(['x'.repeat(500_001)], 'big.yaml'))
  expect(await screen.findByText('The file is larger than 500 KB.')).toBeTruthy()
  expect(posted(fetch, '/api/v1/apis/1/versions/v/openapi')).toBeUndefined()
})
test('consumer subscribes to a plan', async () => {
  setSession({ accessToken: 't', user: { id: 'u', name: 'A', email: 'a@example.com', role: 'CONSUMER' } })
  const fetch = server({
    '/api/v1/marketplace/apis/1/plans': [{ id: 'p', name: 'Free', priceCents: 0, monthlyQuota: 10, ratePerMinute: 5 }],
    '/api/v1/organizations': [{ id: 'o', name: 'Acme' }],
  })
  show(<Plans apiId="1" />)
  fireEvent.click(await screen.findByRole('button', { name: 'Subscribe' }))
  await waitFor(() => expect(posted(fetch, '/api/v1/apis/1/subscribe')).toBe('{"organizationId":"o","planId":"p"}'))
})
