import { useState, useEffect } from 'react'
import { api } from './api'

const labels = { RUNNING: 'в процессе', SUCCESS: 'успешно', FAILED: 'ошибка' }

export default function Imports() {
  const [rows, setRows] = useState([])
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)

  async function load() {
    try { setRows(await api('/api/imports')) }
    catch { setMessage('история недоступна') }
  }
  useEffect(() => { load() }, [])

  async function submit(event) {
    event.preventDefault()
    const form = event.currentTarget
    setBusy(true)
    setMessage('')
    try {
      const result = await api('/api/imports', { method: 'POST', body: new FormData(form) })
      setMessage('добавлено групп: ' + result.added)
      form.reset()
    } catch (e) {
      setMessage(e.error || 'не удалось загрузить файл')
    } finally {
      setBusy(false)
      load()
    }
  }

  return <>
    <h2>импорт групп</h2>
    <p>загрузи JSON до 1 МБ <a href="/bands.json" download>скачать пример</a></p>
    <form onSubmit={submit}>
      <input type="file" name="file" required accept=".json,application/json" />
      <button disabled={busy}>{busy ? 'загрузка…' : 'импортировать'}</button>
    </form>
    <p role="status">{message}</p>
    <h2>история импорта</h2>
    <button onClick={load}>обновить</button>
    <table>
      <thead><tr><th>ID</th><th>статус</th><th>пользователь</th><th>добавлено групп</th></tr></thead>
      <tbody>{rows.map(r => <tr key={r.id}>
        <td>{r.id}</td><td>{labels[r.status]}</td><td>{r.username}</td>
        <td>{r.status === 'SUCCESS' ? r.added : '—'}</td>
      </tr>)}</tbody>
    </table>
    {!rows.length && <p>пока нет операций</p>}
  </>
}
