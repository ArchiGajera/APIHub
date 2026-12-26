// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { queryClient } from '../api'
import ApiDocs from './ApiDocs'

afterEach(() => { cleanup(); queryClient.clear(); vi.unstubAllGlobals() })

const show = () => render(<QueryClientProvider client={queryClient}><ApiDocs apiId="api-1" /></QueryClientProvider>)

test('shows empty message when no OpenAPI spec is published', async () => {
  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: true, status: 200, json: async () => [] })))
  show()
  expect(await screen.findByText('No OpenAPI specification has been published yet.')).toBeTruthy()
})

test('renders JSON OpenAPI operations, parameters, schemas, and switches versions', async () => {
  const v1 = JSON.stringify({
    openapi: '3.0.3',
    info: { title: 'Weather API', version: '1.0' },
    paths: {
      '/weather/current': {
        get: {
          summary: 'Current reading',
          description: '<img src=x onerror=alert(1)>',
          parameters: [{ name: 'city', in: 'query', required: true, schema: { type: 'string' } }],
          responses: { '200': { description: 'OK', content: { 'application/json': { schema: { type: 'object' } } } } },
        },
      },
    },
  })
  const v2 = 'openapi: 3.1.0\ninfo:\n  title: Weather v2\npaths: {}\n'
  vi.stubGlobal('fetch', vi.fn(async () => ({
    ok: true, status: 200,
    json: async () => [
      { version: 'v1', spec: v1, updatedAt: '2026-12-26T00:00:00Z' },
      { version: 'v2', spec: v2, updatedAt: '2026-12-26T01:00:00Z' },
    ],
  })))
  show()
  expect(await screen.findByText('Weather API')).toBeTruthy()
  expect(screen.getByText('/weather/current')).toBeTruthy()
  expect(screen.getByText('city')).toBeTruthy()
  expect(document.querySelector('img')).toBeNull()

  fireEvent.change(screen.getByLabelText('Documentation version'), { target: { value: 'v2' } })
  expect(await screen.findByText(/YAML specification provided/)).toBeTruthy()
})
