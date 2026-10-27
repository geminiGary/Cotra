import request from '@/utils/request'

export const listPhotos = (tripId) => request.get(`/trips/${tripId}/photos`)
export const uploadPhoto = (formData) => request.post('/photos', formData)
export const updatePhoto = (id, data) => request.put(`/photos/${id}`, data)
export const deletePhoto = (id) => request.delete(`/photos/${id}`)
export const reorderPhotos = (tripId, photoIds) =>
  request.put('/photos/order', { tripId, photoIds })
