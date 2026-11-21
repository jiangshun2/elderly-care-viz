/**
 * ============================================================
 *  前后端接口清单与联调对照表
 *
 *  约定：
 *    GET  /api/v1/{模块}/{资源}?query
 *    统一响应体 { code: 0, data: {...}, message: 'ok' }
 *
 *  本文件仅声明"前端将要调用的真实端点"，
 *  Mock 层按同样的路径返回数据，切换真实后端时前端零改动。
 * ============================================================
 */
export const API = {
  auth: {
    login:           'POST /api/v1/auth/login',
    current:         'GET /api/v1/auth/current',
    logout:          'POST /api/v1/auth/logout'
  },
  overview: {
    kpi:             'GET /api/v1/overview/kpi',
    notices:         'GET /api/v1/overview/notices'
  },
  health: {
    summary:         'GET /api/v1/health/summary',
    indicatorTrend:  'GET /api/v1/health/indicator-trend',
    ageProfile:      'GET /api/v1/health/age-profile',
    chronic:         'GET /api/v1/health/chronic-disease',
    communityCompare:'GET /api/v1/health/community-compare',
    riskScore:       'GET /api/v1/health/risk-score',
    abnormalList:    'GET /api/v1/health/abnormal-list',
    followupHistory: 'GET /api/v1/health/abnormal/:id/history',
    followupAction:  'POST /api/v1/health/abnormal/:id/actions'
  },
  service: {
    summary:         'GET /api/v1/service/summary',
    demandTrend:     'GET /api/v1/service/demand-trend',
    typeRank:        'GET /api/v1/service/type-rank',
    heatmap:         'GET /api/v1/service/heatmap',
    supplyGap:       'GET /api/v1/service/supply-gap',
    satisfaction:    'GET /api/v1/service/satisfaction',
    orderList:       'GET /api/v1/service/order-list',
    orderCandidates: 'GET /api/v1/service/order-candidates',
    createOrder:     'POST /api/v1/service/orders',
    orderStaff:      'GET /api/v1/service/orders/:id/staff',
    orderHistory:    'GET /api/v1/service/orders/:id/history',
    orderAction:     'POST /api/v1/service/orders/:id/actions'
  },
  emergency: {
    stream:          'GET /api/v1/emergency/stream (text/event-stream)',
    overview:        'GET /api/v1/emergency/overview',
    typeDist:        'GET /api/v1/emergency/type-dist',
    hourDist:        'GET /api/v1/emergency/hour-dist',
    funnel:          'GET /api/v1/emergency/handle-funnel',
    responseTrend:   'GET /api/v1/emergency/response-trend',
    eventList:       'GET /api/v1/emergency/event-list',
    responders:      'GET /api/v1/emergency/events/:id/responders',
    history:         'GET /api/v1/emergency/events/:id/history',
    action:          'POST /api/v1/emergency/events/:id/actions',
    escalations:     'GET /api/v1/emergency/escalations',
    escalate:        'POST /api/v1/emergency/escalations',
    ackEscalation:   'POST /api/v1/emergency/escalations/:id/ack'
  },
  staff: {
    overview:        'GET /api/v1/staff/overview',
    distribution:    'GET /api/v1/staff/distribution',
    responseTime:    'GET /api/v1/staff/response-time',
    loadSatisfaction:'GET /api/v1/staff/load-satisfaction',
    skillRadar:      'GET /api/v1/staff/skill-radar',
    staffList:       'GET /api/v1/staff/staff-list'
  },
  audit: {
    list:            'GET /api/v1/audit/list'
  },
  admin: {
    users:           'GET /api/v1/admin/users',
    enabled:         'POST /api/v1/admin/users/:id/enabled',
    resetPassword:   'POST /api/v1/admin/users/:id/reset-password'
  },
  export: {
    capabilities:    'GET /api/v1/export/capabilities',
    csv:             'GET /api/v1/export/:type'
  },
  todo: {
    summary:         'GET /api/v1/todo/summary'
  },
  elder: {
    list:            'GET /api/v1/elder/list',
    detail:          'GET /api/v1/elder/detail/:id'
  }
}
