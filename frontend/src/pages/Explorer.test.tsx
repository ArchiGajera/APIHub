// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import Explorer from './Explorer'

afterEach(() => { cleanup(); vi.unstubAllGlobals() })
const send = (path: string) => {
  render(<Explorer />)
  fireEvent.change(screen.getByLabelText('Gateway path'), { target: { value: path } })
  fireEvent.change(screen.getByLabelText('API key'), { target: { value: 'ah_live_abcdefSECRET' } })
  fireEvent.click(screen.getByRole('button', { name: 'Send request' }))
}

test('sends to the gateway and masks the key', async () => {
  const fetch = vi.fn().mockResolvedValue({ status: 200, headers: new Headers(), text: async () => 'ok-body' })
  vi.stubGlobal('fetch', fetch)
  send('/gateway/weather/v1/weather/current?city=Surat')
  expect(await screen.findByText('ok-body')).toBeTruthy()
  expect(fetch.mock.calls[0][0]).toBe('/gateway/weather/v1/weather/current?city=Surat')
  expect(document.body.textContent).not.toContain('SECRET')
})
test.each(['https://evil.example/gateway/x', '//evil.example/gateway/x', '/gateway/../api/v1/auth/me'])('refuses %s', path => {
  const fetch = vi.fn()
  vi.stubGlobal('fetch', fetch)
  send(path)
  expect(screen.getByRole('alert').textContent).toBe('The path must start with /gateway/.')
  expect(fetch).not.toHaveBeenCalled()
})
