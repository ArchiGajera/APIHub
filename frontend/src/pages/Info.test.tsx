// @vitest-environment jsdom
import { afterEach, expect, test } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { setSession } from '../session'
import Info, { infoPages } from './Info'
import Profile from './Profile'

afterEach(cleanup)

test.each(infoPages)('%s page renders', page => {
  render(<MemoryRouter><Info page={page} /></MemoryRouter>)
  expect(screen.getByRole('heading', { level: 1 }).textContent!.toLowerCase()).toBe(page)
})
test('profile shows the signed-in user', () => {
  setSession({ accessToken: 't', user: { id: '1', name: 'Asha', email: 'asha@example.com', role: 'PROVIDER' } })
  render(<Profile />)
  expect(screen.getByText('asha@example.com')).toBeTruthy()
})
