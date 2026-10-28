import request from '@/utils/request'

export const pageTrips = (params) => request.get('/trips', { params })
export const getTrip = (id) => request.get(`/trips/${id}`)
export const createTrip = (data) => request.post('/trips', data)
export const updateTrip = (id, data) => request.put(`/trips/${id}`, data)
export const deleteTrip = (id) => request.delete(`/trips/${id}`)

export const getCompanions = (id) => request.get(`/trips/${id}/companions`)
export const addCompanions = (id, userIds) => request.post(`/trips/${id}/companions`, { userIds })
export const removeCompanion = (id, userId) => request.delete(`/trips/${id}/companions/${userId}`)
