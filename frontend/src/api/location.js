import request from '@/utils/request'

export const getRegionTree = () => request.get('/regions/tree')
export const getLocations = (regionId) => request.get('/locations', { params: { regionId } })
