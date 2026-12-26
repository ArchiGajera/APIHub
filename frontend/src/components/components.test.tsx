// @vitest-environment jsdom
import { afterEach, expect, test, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import DataTable from './DataTable'
import { ErrorState } from './ui'
import ServerStatus from './ServerStatus'

afterEach(() => { cleanup(); vi.unstubAllGlobals() })
const columns = [{ header: 'Name', cell: (r: { name: string }) => r.name }]

test('table shows the empty message', () => {
  render(<DataTable columns={columns} rows={[]} rowKey={r => r.name} empty="No keys yet" />)
  expect(screen.getByText('No keys yet')).toBeTruthy()
})
test('table shows rows', () => {
  render(<DataTable columns={columns} rows={[{ name: 'Weather' }]} rowKey={r => r.name} empty="" />)
  expect(screen.getByRole('cell', { name: 'Weather' })).toBeTruthy()
})
test('retry button calls back', () => {
  const retry = vi.fn()
  render(<ErrorState message="Failed" onRetry={retry} />)
  fireEvent.click(screen.getByRole('button'))
  expect(retry).toHaveBeenCalledOnce()
})
test.each([[true, 'Server is running'], [false, 'Server is unavailable']])('health ok=%s', async (ok, text) => {
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok }))
  render(<ServerStatus />)
  expect(await screen.findByText(text)).toBeTruthy()
})
