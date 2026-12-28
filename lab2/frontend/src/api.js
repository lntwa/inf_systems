export let token = ""
export function authorize(value) { token = value }

export async function api(url, options = {}) {
  const res = await fetch(url, {
    headers: { Authorization: 'Basic ' + token,
      ...(options.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }) },
    ...options,
  })
  if (res.status === 204) return null
  const body = await res.json().catch(() => null)
  if (!res.ok) throw body ?? { error: 'ошибка ' + res.status }
  return body
}