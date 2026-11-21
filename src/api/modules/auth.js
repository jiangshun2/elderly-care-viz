import request from '../request'

export const login = (credentials) => request.post('/auth/login', credentials)
export const getCurrentUser = () => request.get('/auth/current')
export const logout = () => request.post('/auth/logout')
