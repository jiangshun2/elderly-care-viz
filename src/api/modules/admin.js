import request from '../request'

/** 账号管理（仅平台管理员） */
export const getUsers = () => request.get('/admin/users')

export const setUserEnabled = (id, value) => request.post(`/admin/users/${id}/enabled`, null, { params: { value } })

export const resetUserPassword = (id) => request.post(`/admin/users/${id}/reset-password`)
