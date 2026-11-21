import request from '../request'
import { withGlobalQuery } from '../query'

/**
 * 服务人员与响应时间
 */
export const getStaffOverview = () => request.get('/staff/overview', { params: withGlobalQuery() })

export const getDistribution = () => request.get('/staff/distribution', { params: withGlobalQuery() })

export const getResponseTime = () => request.get('/staff/response-time', { params: withGlobalQuery() })

export const getLoadSatisfaction = () => request.get('/staff/load-satisfaction', { params: withGlobalQuery() })

export const getSkillRadar = () => request.get('/staff/skill-radar', { params: withGlobalQuery() })

export const getStaffList = (params = {}) => request.get('/staff/staff-list', { params: withGlobalQuery(params) })
