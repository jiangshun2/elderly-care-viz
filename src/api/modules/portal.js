import request from '../request'

/**
 * 养老服务门户：找养老院、老年大学、养老保健品、机构入驻与养老咨询。
 * 浏览类接口无需登录，提交类接口需要个人账号。
 */
export const getPortalSummary = () => request.get('/portal/summary')

export const getInstitutions = (params = {}) => request.get('/portal/institutions', { params })

export const getCourses = (params = {}) => request.get('/portal/courses', { params })

export const getProducts = (params = {}) => request.get('/portal/products', { params })

export const applyInstitution = (data) => request.post('/portal/institutions', data)

export const submitConsultation = (data) => request.post('/portal/consultations', data)

export const purchaseProduct = (data) => request.post('/portal/purchases', data)

/* ---------- 详情 ---------- */
export const getInstitution = (id) => request.get(`/portal/institutions/${id}`)

export const getCourse = (id) => request.get(`/portal/courses/${id}`)

export const getProduct = (id) => request.get(`/portal/products/${id}`)
