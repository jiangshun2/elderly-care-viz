import request from '../request'

export const login = (credentials) => request.post('/auth/login', credentials)
export const sendRegisterCode = (email) => request.post('/auth/register/code', { email })
export const register = (payload) => request.post('/auth/register', payload)
export const getCurrentUser = () => request.get('/auth/current')
export const logout = () => request.post('/auth/logout')
