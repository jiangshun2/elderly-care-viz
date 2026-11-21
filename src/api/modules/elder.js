import request from '../request'
import { withGlobalQuery } from '../query'

/**
 * 老人档案
 */
export const getElderList = (params = {}) => request.get('/elder/list', { params: withGlobalQuery(params) })

export const getElderDetail = (id) => request.get(`/elder/detail/${id}`)
