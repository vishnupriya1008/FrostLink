import { useEffect, useState } from 'react'

const labels = {
  AMAZON_DYNAMODB: 'Loaded from Amazon DynamoDB',
  LOCAL_JSON: 'Loaded from local file',
  LOCAL_JSON_FALLBACK: 'Using local backup'
}

type Network = {
  storageSource: keyof typeof labels
  totalServices: number
  totalStations: number
}
type Result = Network | 'loading' | 'unavailable'

function validNetwork(value: unknown): value is Network {
  if (!value || typeof value !== 'object') return false
  const data = value as Partial<Network>
  return typeof data.storageSource === 'string'
    && Object.hasOwn(labels, data.storageSource)
    && [data.totalServices, data.totalStations].every(n =>
      typeof n === 'number' && Number.isSafeInteger(n) && n > 0)
}

export default function TimetableStatus() {
  const [status, setStatus] = useState<Result>('loading')
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    let active = true
    const controller = new AbortController()
    const timer = window.setTimeout(() => controller.abort(), 5000)
    async function readNetwork() {
      try {
        const response = await fetch('/api/v1/recovery/network', {
          signal: controller.signal, cache: 'no-store'
        })
        if (!response.ok) throw new Error('Network summary unavailable')
        const data: unknown = await response.json()
        if (active) setStatus(validNetwork(data) ? data : 'unavailable')
      } catch {
        if (active) setStatus('unavailable')
      } finally {
        window.clearTimeout(timer)
      }
    }
    void readNetwork()
    return () => {
      active = false
      window.clearTimeout(timer)
      controller.abort()
    }
  }, [attempt])

  const network = typeof status === 'object' ? status : null
  const fallback = network?.storageSource === 'LOCAL_JSON_FALLBACK'
  const warning = fallback || status === 'unavailable'
  const label = network ? labels[network.storageSource]
    : status === 'loading' ? 'Checking timetable source…' : 'Timetable source unavailable'

  return (
    <section aria-label="Timetable source" style={{
      display: 'flex', alignItems: 'center', flexWrap: 'wrap', gap: '6px 14px',
      marginTop: 12, padding: '9px 14px', borderRadius: 12, fontSize: 14,
      color: warning ? '#844508' : '#183f68',
      background: warning ? '#fff4d9' : '#fff',
      border: '1px solid ' + (warning ? '#ebcc89' : '#dbe5f0')
    }}>
      <div role="status" aria-live="polite" style={{
        display: 'flex', alignItems: 'center', flexWrap: 'wrap', flex: '1 1 250px', gap: '4px 16px'
      }}>
        <strong style={{
  display: 'inline-flex',
  alignItems: 'center',
  gap: 8,
  fontSize: 15,
  fontWeight: 650,
  letterSpacing: 'normal',
  lineHeight: 1.5
}}>
          <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8">
            <ellipse cx="12" cy="5" rx="9" ry="3.5"/>
            <path d="M3 5v14c0 4.7 18 4.7 18 0V5M3 12c0 4.7 18 4.7 18 0"/>
          </svg>
          {label}
        </strong>
        {network && <span>{network.totalStations} stations · {network.totalServices} simulated services · IST</span>}
        {fallback && <span>Cloud timetable unavailable at startup. Routes use the bundled schedule.</span>}
      </div>
      <button type="button" disabled={status === 'loading'}
        title="Read the running backend’s timetable source again"
        style={{padding:'6px 10px', fontSize:13}}
        onClick={() => { setStatus('loading'); setAttempt(n => n + 1) }}>
        {status === 'unavailable' ? 'Retry' : 'Refresh status'}
      </button>
    </section>
  )
}
