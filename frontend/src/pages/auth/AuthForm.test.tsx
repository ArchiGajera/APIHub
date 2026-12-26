// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import AuthForm from './AuthForm'

afterEach(() => { cleanup(); vi.unstubAllGlobals() })
const show = () => render(<MemoryRouter><AuthForm mode="login" /></MemoryRouter>)
const send = () => fireEvent.click(screen.getByRole('button', { name: 'Log in' }))
const fill = () => {
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'a@example.com' } })
  fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'secret-pass' } })
}

test('invalid input is not sent', async () => {
  const fetch = vi.fn(); vi.stubGlobal('fetch', fetch)
  show(); send()
  expect(await screen.findByText('Enter a valid email')).toBeTruthy()
  expect(fetch).not.toHaveBeenCalled()
})
test('server message is shown', async () => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, json: async () => ({ message: 'Wrong email or password' }) }))
  show(); fill(); send()
  expect((await screen.findByRole('alert')).textContent).toBe('Wrong email or password')
})
