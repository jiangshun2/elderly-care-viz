import request from '../request'

/** 社区管理：账号治理、个人账号权限分配与养老机构入驻审核 */
export const getAccounts = () => request.get('/admin/accounts')

export const setAccountEnabled = (id, value) => request.post(`/admin/accounts/${id}/enabled`, null, { params: { value } })

export const resetAccountPassword = (id) => request.post(`/admin/accounts/${id}/reset-password`)

export const grantAccountModules = (id, modules) => request.post(`/admin/accounts/${id}/permissions`, { modules })

export const getApplications = (params = {}) => request.get('/admin/applications', { params })

export const reviewApplication = (id, action, note) => request.post(`/admin/applications/${id}/review`, { action, note })

/* ---------- 字段级权限策略 ---------- */
export const getFieldPolicies = () => request.get('/admin/field-policies')

export const updateFieldPolicy = (role, resource, allowed) => request.post('/admin/field-policies', { role, resource, allowed })
