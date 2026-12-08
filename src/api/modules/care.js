import request from '../request'

/** 五端闭环走真实接口。模拟模式不会调用这里。 */
export const workspace = () => request.get('/care/workspace')
export const summary = (community) => request.get('/care/summary', { params: { community } })
export const linkSelf = (elderId) => request.post('/care/link-self', { elderId })
export const createOrder = (body) => request.post('/care/orders', body)
export const orderAction = (id, body) => request.post(`/care/orders/${id}/actions`, body)
export const submitFollowup = (id, body) => request.post(`/care/followups/${id}`, body)
export const createEvent = (body) => request.post('/care/events', body)
export const eventAction = (id, body) => request.post(`/care/events/${id}/actions`, body)
export const requestBinding = (body) => request.post('/care/bindings', body)
export const reviewBinding = (id, body) => request.post(`/care/bindings/${id}/review`, body)
export const revokeBinding = (id, reason) => request.post(`/care/bindings/${id}/revoke`, { reason })
