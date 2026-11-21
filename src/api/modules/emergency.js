import request from '../request'
import { withGlobalQuery } from '../query'

/**
 * 紧急事件
 */
export const getEmergencyOverview = () => request.get('/emergency/overview', { params: withGlobalQuery() })

export const getTypeDist = (params = {}) => request.get('/emergency/type-dist', { params: withGlobalQuery(params) })

export const getHourDist = () => request.get('/emergency/hour-dist', { params: withGlobalQuery() })

export const getHandleFunnel = () => request.get('/emergency/handle-funnel', { params: withGlobalQuery() })

export const getResponseTrend = (params = {}) => request.get('/emergency/response-trend', { params: withGlobalQuery(params) })

export const getEventList = (params = {}) => request.get('/emergency/event-list', { params: withGlobalQuery(params) })

export const getEventResponders = (id) => request.get(`/emergency/events/${id}/responders`, { params: withGlobalQuery() })

export const getEventHistory = (id) => request.get(`/emergency/events/${id}/history`, { params: withGlobalQuery() })

export const applyEventAction = (id, data) => request.post(`/emergency/events/${id}/actions`, data, { params: withGlobalQuery() })

/* ---------- 超时升级与送达确认 ---------- */
export const escalateEvent = (data) => request.post('/emergency/escalations', data)

export const getPendingEscalations = () => request.get('/emergency/escalations', { params: withGlobalQuery() })

export const ackEscalation = (id) => request.post(`/emergency/escalations/${id}/ack`)
