import { useEffect, useState } from 'react'
import { getHealth } from '../api/health.js'

const LABELS = {
  checking: 'Checking backend…',
  up: 'Backend: online',
  'db-down': 'Backend: online, database offline',
  down: 'Backend: offline',
}

/** Small footer badge showing whether the backend is reachable. Useful while developing. */
export default function ApiStatus() {
  const [status, setStatus] = useState('checking')

  useEffect(() => {
    const controller = new AbortController()
    getHealth({ signal: controller.signal })
      .then(() => setStatus('up'))
      .catch((error) => {
        if (error.name === 'AbortError') return
        setStatus(error.status === 503 ? 'db-down' : 'down')
      })
    return () => controller.abort()
  }, [])

  return (
    <span className={`api-status api-status--${status}`} role="status">
      {LABELS[status]}
    </span>
  )
}
