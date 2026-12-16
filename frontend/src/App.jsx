import { useEffect, useState } from 'react'
import './Styles.css'
import { clearSession, getSession, saveSession } from './api'
import { go } from './Router'
import Login from './Login'
import Register from './Register'
import Dashboard from './Dashboard'
import TrackingPage from './TrackingPage';
import ReturnsPage from './ReturnsPage';
import CustomerQuotes from './CustomerQuotes'

function useHash() {
  const read = () => window.location.hash.slice(1) || '/'
  const [hash, setHash] = useState(read)
  useEffect(() => {
    const onChange = () => setHash(read())
    window.addEventListener('hashchange', onChange)
    return () => window.removeEventListener('hashchange', onChange)
  }, [])
  return hash
}

export default function App() {
  const [path, query] = useHash().split('?')
  const [session, setSession] = useState(getSession)

  useEffect(() => {
    if (!session && path !== '/login' && path !== '/register') go('/login')
    if (session && ['/', '/login', '/register'].includes(path)) go('/overview')
  }, [session, path])

  function logout() {
    clearSession()
    setSession(null)
    go('/login')
  }

  if (!session) {
    if (path === '/register') return <Register />
    return (
      <Login
        registered={query === 'registered=1'}
        onLogin={(s) => {
          saveSession(s)
          setSession(s)
        }}
      />
    )
  }
  

  if (path === '/tracking') return <TrackingPage />
  if (path === '/returns') return <ReturnsPage />


  return <Dashboard session={session} path={path} onLogout={logout} />
}