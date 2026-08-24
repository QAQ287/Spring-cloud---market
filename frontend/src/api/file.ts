import request from '@/utils/request'

/**
 * 上传头像
 */
export function uploadAvatar(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request<{ url: string }>({
    url: '/file/upload/avatar',
    method: 'post',
    data: formData
  })
}

/**
 * 上传图片（通用）
 */
export function uploadImage(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request<{ url: string }>({
    url: '/file/upload/image',
    method: 'post',
    data: formData
  })
}

/**
 * 上传商品图片
 */
export function uploadProductImage(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request<{ url: string }>({
    url: '/file/upload/product',
    method: 'post',
    data: formData
  })
}
