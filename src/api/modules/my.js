import request from '../request'

/** 个人中心 */
export const getMyInstitutions = () => request.get('/my/institutions')

export const getMyPurchases = () => request.get('/my/purchases')

export const getMyConsultations = () => request.get('/my/consultations')

export const getInstitutionProfile = () => request.get('/institution/profile')

export const updateInstitutionProfile = (data) => request.put('/institution/profile', data)
