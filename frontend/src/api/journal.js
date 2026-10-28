import request from '@/utils/request'

export const listJournals = (tripId) => request.get(`/trips/${tripId}/journals`)
export const createJournal = (tripId, data) => request.post(`/trips/${tripId}/journals`, data)
export const updateJournal = (id, data) => request.put(`/journals/${id}`, data)
export const deleteJournal = (id) => request.delete(`/journals/${id}`)
