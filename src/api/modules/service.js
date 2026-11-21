import request from '../request'
import { withGlobalQuery } from '../query'

/**
 * 服务需求
 */
export const getServiceSummary = () => request.get('/service/summary', { params: withGlobalQuery() })

export const getDemandTrend = (params = {}) => request.get('/service/demand-trend', { params: withGlobalQuery(params) })

export const getTypeRank = () => request.get('/service/type-rank', { params: withGlobalQuery() })

export const getHeatmap = () => request.get('/service/heatmap', { params: withGlobalQuery() })

export const getSupplyGap = () => request.get('/service/supply-gap', { params: withGlobalQuery() })

export const getSatisfaction = () => request.get('/service/satisfaction', { params: withGlobalQuery() })

export const getOrderList = (params = {}) => request.get('/service/order-list', { params: withGlobalQuery(params) })

export const getOrderCandidates = async (params = {}) => {
  const result = await request.get('/service/order-candidates', { params: withGlobalQuery(params) })
  return Array.isArray(result) ? result : (result?.list || [])
}

export const createServiceOrder = (data) => request.post('/service/orders', data, { params: withGlobalQuery() })

export const getOrderStaff = (id) => request.get(`/service/orders/${id}/staff`, { params: withGlobalQuery() })

export const getOrderHistory = (id) => request.get(`/service/orders/${id}/history`, { params: withGlobalQuery() })

export const applyOrderAction = (id, data) => request.post(`/service/orders/${id}/actions`, data, { params: withGlobalQuery() })
