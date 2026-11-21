import request from '../request'

/** 审计日志（近期关键操作） */
export const getAuditList = (params = {}) => request.get('/audit/list', { params })
