import request from '@/utils/request'

/** 商家入驻申请表 */
export interface StoreApplyForm {
  storeName: string       // 店铺名称
  storeType: string       // personal=个人 enterprise=企业
  category: string        // 经营类目
  legalName: string       // 法人姓名
  idCardNo: string        // 身份证号
  businessLicense: string // 统一社会信用代码
  phone: string           // 联系电话
  email?: string          // 邮箱
  address: string         // 店铺地址
  description: string     // 店铺描述
  images?: string         // 资质图片URL（JSON数组）
}

/** 申请状态查询 */
export interface ApplyStatus {
  id: number
  storeName: string
  status: number      // 0=待审核 1=通过 2=拒绝
  rejectReason?: string
  createTime: string
}

/** 提交商家入驻申请 */
export function submitMerchantApply(data: StoreApplyForm) {
  return request({
    url: '/store/manage/apply',
    method: 'post',
    data
  })
}

/** 查询我的入驻申请状态 */
export function getMyApplyStatus() {
  return request<ApplyStatus>({
    url: '/store/manage/apply/my',
    method: 'get'
  })
}
