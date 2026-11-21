import request from '../request'
import { withGlobalQuery } from '../query'

/**
 * 待办与超时汇总
 */
export const getTodoSummary = () => request.get('/todo/summary', { params: withGlobalQuery() })
