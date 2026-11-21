import request from '../request'
import { withGlobalQuery } from '../query'

/**
 * 总览驾驶舱
 * 后端对应接口见 src/api/endpoints.js
 */
export const getKpi = () => request.get('/overview/kpi', { params: withGlobalQuery() })

export const getNotices = () => request.get('/overview/notices', { params: withGlobalQuery() })
