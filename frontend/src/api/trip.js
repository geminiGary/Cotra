import request from '@/utils/request'

export const getTrip = (tripId, signal) => request.get(`/trips/${encodeURIComponent(tripId)}`, { signal, silentError: true })
