const baseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

async function request(method, path, body, options = {}) {
  const url = new URL(`${baseUrl}${path}`, window.location.origin)
  Object.entries(options.params || {}).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') url.searchParams.set(key, value)
  })
  const token = localStorage.getItem('localboost_token')
  const response = await fetch(url, {
    method,
    headers: {
      ...(body === undefined ? {} : { 'Content-Type': 'application/json' }),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: options.signal,
  })
  const data = response.status === 204 ? null : await response.json().catch(() => null)
  if (!response.ok) {
    if (response.status === 401 && token) {
      localStorage.removeItem('localboost_token')
      if (window.location.pathname !== '/login') window.location.assign('/login')
    }
    const error = new Error(data?.message || 'Request failed')
    error.response = { status: response.status, data }
    throw error
  }
  return { data }
}

export default {
  get: (path, options) => request('GET', path, undefined, options),
  post: (path, body, options) => request('POST', path, body, options),
  put: (path, body) => request('PUT', path, body),
  delete: path => request('DELETE', path),
}
