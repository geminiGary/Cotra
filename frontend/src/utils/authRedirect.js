// Restrict login redirects to known local screens, including a queried trip.
export function getLoginRedirect(value) {
  if (value === '/profile') return value
  if (typeof value !== 'string') return '/profile'
  const match = value.match(/^\/trip-detail(?:\/([1-9]\d{0,18}))?\/?$/)
  if (match && (!match[1] || BigInt(match[1]) <= 9223372036854775807n)) return value
  return '/profile'
}
