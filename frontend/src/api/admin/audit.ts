import request from '@/utils/request'

// 内容审核接口类型
export interface ContentAudit {
  id: number
  targetType: string
  targetId: number
  content: string
  status: number
  rejectReason?: string
  auditor?: string
  auditTime?: string
  createTime?: string
}

// 获取待审核列表
export function getPendingAudits(params: { page: number; size: number; targetType?: string }) {
  return request({
    url: '/audit/pending',
    method: 'get',
    params
  })
}

// 获取审核详情
export function getAuditDetail(id: number) {
  return request<ContentAudit>({
    url: `/audit/${id}`,
    method: 'get'
  })
}

// 审核通过
export function passAudit(id: number, auditor: string) {
  return request({
    url: `/audit/pass/${id}`,
    method: 'post',
    params: { auditor }
  })
}

// 审核驳回
export function rejectAudit(id: number, auditor: string, reason: string) {
  return request({
    url: `/audit/reject/${id}`,
    method: 'post',
    params: { auditor, reason }
  })
}
