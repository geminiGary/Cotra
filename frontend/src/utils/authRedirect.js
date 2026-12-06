// Accept only known local screens, including a trip lookup or editor.
export function getLoginRedirect(value) {
  if (typeof value !== 'string' || !value.startsWith('/') || value.startsWith('//') || /[\\\r\n]/.test(value)) return '/trips'
  try {
    const url = new URL(value, 'https://cotra.local')
    if (url.origin !== 'https://cotra.local' || url.hash) return '/trips'
    if (url.pathname === '/trips') {
      const role = url.searchParams.get('role')
      return ['owner', 'member'].includes(role) ? `/trips?role=${role}` : '/trips'
    }
    if (url.pathname === '/profile' || url.pathname === '/trip-create') return url.pathname
    const match = url.pathname.match(/^\/(trip-detail|trip-edit)(?:\/([1-9]\d{0,18}))?\/?$/)
    if (!match || (match[1] === 'trip-edit' && !match[2]) || (match[2] && BigInt(match[2]) > 9223372036854775807n)) return '/trips'
    return url.pathname
  } catch { return '/trips' }
}
