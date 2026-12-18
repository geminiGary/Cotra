import request from '@/utils/request'

export const getTrip = (tripId, signal) => request.get(`/trips/${encodeURIComponent(tripId)}`, { signal, silentError: true })
export const createTrip = data => request.post('/trips', data, { silentError: true })
export const updateTrip = (tripId, data) => request.put(`/trips/${encodeURIComponent(tripId)}`, data, { silentError: true })
export const deleteTrip = tripId => request.delete(`/trips/${encodeURIComponent(tripId)}`, { silentError: true })

export const listMyTrips = (role = 'all', signal) => request.get('/trips', { params: { role }, signal, silentError: true })
export const listTripMembers = (tripId, signal) => request.get(`/trips/${encodeURIComponent(tripId)}/members`, { signal, silentError: true })
export const addTripMember = (tripId, username) => request.post(`/trips/${encodeURIComponent(tripId)}/members`, { username }, { silentError: true })
export const removeTripMember = (tripId, userId) => request.delete(`/trips/${encodeURIComponent(tripId)}/members/${encodeURIComponent(userId)}`, { silentError: true })
