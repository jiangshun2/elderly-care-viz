import request from '../request'
import { withGlobalQuery } from '../query'

/**
 * 健康指标
 */
export const getHealthSummary = () => request.get('/health/summary', { params: withGlobalQuery() })

export const getIndicatorTrend = (params = {}) => request.get('/health/indicator-trend', { params: withGlobalQuery(params) })

export const getAgeProfile = () => request.get('/health/age-profile', { params: withGlobalQuery() })

export const getChronicDisease = () => request.get('/health/chronic-disease', { params: withGlobalQuery() })

export const getCommunityCompare = () => request.get('/health/community-compare', { params: withGlobalQuery() })

export const getRiskScore = () => request.get('/health/risk-score', { params: withGlobalQuery() })

export const getAbnormalList = (params = {}) => request.get('/health/abnormal-list', { params: withGlobalQuery(params) })

export const applyAbnormalFollowup = (id, data) => request.post(`/health/abnormal/${id}/actions`, data, { params: withGlobalQuery() })

export const getAbnormalFollowupHistory = (id) => request.get(`/health/abnormal/${id}/history`, { params: withGlobalQuery() })
