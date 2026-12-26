// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import RequireRole from './RequireRole'
import { restore, setSession } from '../session'

afterEach(cleanup)
const show = () => render(<MemoryRouter initialEntries={['/admin']}><Routes>
  <Route path="/admin" element={<RequireRole role="ADMIN">secret</RequireRole>} />
  <Route path="/login" element="login page" />
  <Route path="/consumer" element="consumer page" />
</Routes></MemoryRouter>)
const as = (role: 'ADMIN' | 'CONSUMER') => setSession({ accessToken: 't', user: { id: '1', name: 'A', email: 'a@example.com', role } })

test('refresh is requested only once', async () => {
  const fetch = vi.fn().mockResolvedValue({ ok: false })
  vi.stubGlobal('fetch', fetch)
  await Promise.all([restore(), restore()])
  expect(fetch).toHaveBeenCalledOnce()
})
test('anonymous goes to login', () => { setSession(null); show(); expect(screen.getByText('login page')).toBeTruthy() })
test('wrong role is redirected', () => { as('CONSUMER'); show(); expect(screen.getByText('consumer page')).toBeTruthy() })
test('right role sees the page', () => { as('ADMIN'); show(); expect(screen.getByText('secret')).toBeTruthy() })
