import { useEffect, useState } from 'react'
export default function ServerStatus() {
  const [text, setText] = useState('Checking server…')
  useEffect(() => {
    fetch('/api/v1/health').then(r => setText(r.ok ? 'Server is running' : 'Server is unavailable'))
      .catch(() => setText('Server is unavailable'))
  }, [])
  return <p role="status" className="mt-6 text-sm text-slate-600">{text}</p>
}
