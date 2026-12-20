import request from '@/utils/request'

const quiet = { silentError: true }
const read = (path, signal, params) => request.get(path, { ...quiet, signal, params })

export function tripJournal(tripId) {
  const base = '/trips/' + encodeURIComponent(tripId)
  const settlements = base + '/expense-settlements'
  return {
    visits: signal => read(base + '/visits', signal),
    saveVisit: (id, data) => id
      ? request.put(base + '/visits/' + id, data, quiet)
      : request.post(base + '/visits', data, quiet),
    deleteVisit: (id, params) => request.delete(base + '/visits/' + id, { ...quiet, params }),
    photos: (signal, params) => read(base + '/photos', signal, params),
    reorderPhotos: (originalPhotoIds, photoIds) =>
      request.put(base + '/photos/order', { originalPhotoIds, photoIds }, quiet),
    upload(file, visitId, signal) {
      const body = new FormData()
      body.append('file', file)
      if (visitId) body.append('visitId', visitId)
      return request.post(base + '/photos', body, { ...quiet, signal, timeout: 90000 })
    },
    movePhotos: (photoIds, visitId) => request.post(base + '/photos/move', { photoIds, visitId }, quiet),
    deletePhotos: photoIds => photoIds.length === 1
      ? request.delete(base + '/photos/' + photoIds[0], quiet)
      : request.post(base + '/photos/delete', { photoIds }, quiet),
    notes: (signal, params) => read(base + '/notes', signal, params),
    saveNote: (id, data) => id
      ? request.put(base + '/notes/' + id, data, quiet)
      : request.post(base + '/notes', data, quiet),
    deleteNote: id => request.delete(base + '/notes/' + id, quiet),
    expenses: signal => read(base + '/expenses', signal),
    expenseTotals: signal => read(base + '/expense-totals', signal),
    addExpense: data => request.post('/expenses', { ...data, tripId }, quiet),
    deleteExpense: id => request.delete('/expenses/' + id, quiet),
    preview: signal => read(settlements + '/preview', signal),
    settle: expectedExpenseIds => request.post(settlements, { confirmed: true, expectedExpenseIds }, quiet),
    history: signal => read(settlements, signal),
    settlement: (id, signal) => read(settlements + '/' + id, signal)
  }
}

export const regions = (parentId, signal) => read('/regions', signal, { parentId })
export const statistics = signal => read('/users/me/statistics', signal)
export const footprints = signal => read('/users/me/footprints', signal)
export const memories = (type, params, signal) => read('/users/me/' + type, signal, params)
export const myNote = (id, signal) => read('/users/me/notes/' + id, signal)
