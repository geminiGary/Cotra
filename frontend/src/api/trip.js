import request from '@/utils/request'

export const getTrip = (tripId, signal) => request.get(`/trips/${encodeURIComponent(tripId)}`, { signal, silentError: true })
export const createTrip = data => request.post('/trips', data, { silentError: true })
export const updateTrip = (tripId, data) => request.put(`/trips/${encodeURIComponent(tripId)}`, data, { silentError: true })
export const deleteTrip = tripId => request.delete(`/trips/${encodeURIComponent(tripId)}`, { silentError: true })
