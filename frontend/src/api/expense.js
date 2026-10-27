import request from '@/utils/request'

export const listExpenses = (tripId) => request.get(`/trips/${tripId}/expenses`)
export const createExpense = (tripId, data) => request.post(`/trips/${tripId}/expenses`, data)
export const deleteExpense = (id) => request.delete(`/expenses/${id}`)
export const expenseStat = (tripId) => request.get(`/trips/${tripId}/expenses/stat`)
