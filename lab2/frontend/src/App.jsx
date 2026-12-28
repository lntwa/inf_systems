import Imports from './Imports'
import { api, authorize } from './api'
import { useState } from 'react'
import BandsTable from './BandsTable'
import SpecialOperations from './SpecialOperations'
import Directory from './Directory'
import { DIRECTORIES } from './directories'

export default function App() {
  const [screen, setScreen] = useState('bands')

  const [user, setUser] = useState('')
  const [error, setError] = useState('')

  async function login(event) {
    event.preventDefault()
    const fields = new FormData(event.currentTarget)
    const name = fields.get('username')
    const bytes = new TextEncoder().encode(name + ':' + fields.get('password'))
    authorize(btoa(String.fromCharCode(...bytes)))
    try {
      await api('/api/bands?size=1')
      setUser(name)
      setError('')
    } catch (e) {
      authorize('')
      setError(e.error || 'Не удалось войти')
    }
  }

  if (!user) return <form onSubmit={login}>
    <h1>MusicBand</h1>
    <label>Логин <input name="username" required /></label>{' '}
    <label>Пароль <input type="password" name="password" required /></label>{' '}
    <button>войти</button>
    <p role="alert">{error}</p>
  </form>

  return (
    <div>
      <nav style={{ marginBottom: 12 }}>
        <button disabled={screen === 'bands'} onClick={() => setScreen('bands')}>группы</button>{' '}
        <button disabled={screen === 'special'} onClick={() => setScreen('special')}>доп. функции</button>
        {['albums', 'coordinates', 'persons', 'locations'].map(n => (
          <span key={n}>
            <button disabled={screen === n} onClick={() => setScreen(n)}>
              {DIRECTORIES[n].title}
            </button>{' '}
          </span>
        ))}
        <button disabled={screen === 'imports'} onClick={() => setScreen('imports')}>импорт и история</button>{' '}
        <button onClick={() => { authorize(''); setUser(''); setScreen('bands') }}>выйти ({user})</button>
      </nav>
      {screen === 'imports' && <Imports />}

      {screen === 'bands' && <BandsTable />}
      {screen === 'special' && <SpecialOperations />}
      {['albums', 'coordinates', 'persons', 'locations'].includes(screen) &&
        <Directory name={screen} />}
    </div>
  )
}