<template>
  <div class="profile-container">
    <!-- 公共头部 -->
    <AppHeader />

    <!-- 主体内容 -->
    <el-main class="main-content">
      <el-row :gutter="20">
        <el-col :xs="24" :sm="8" :md="6">
          <el-card class="user-card">
            <div class="avatar-wrapper" @click="showAvatarUpload = true">
              <el-avatar :size="80" :src="userStore.userInfo?.avatar || ''" />
              <div class="avatar-overlay">
                <el-icon><Camera /></el-icon>
                <span>更换头像</span>
              </div>
            </div>
            <h3>{{ userStore.userInfo?.nickname || userStore.userInfo?.username || '用户' }}</h3>
            <p>{{ userStore.userInfo?.phone || '' }}</p>
            <el-tag v-if="userLevel" size="small" type="warning">{{ userLevel }}</el-tag>
          </el-card>

          <el-card class="menu-card">
            <el-menu
              :default-active="activeMenu"
              router
              class="profile-menu"
            >
              <el-menu-item index="/profile/overview">
                <el-icon><House /></el-icon>
                <span>个人概览</span>
              </el-menu-item>
              <el-menu-item index="/orders">
                <el-icon><Document /></el-icon>
                <span>我的订单</span>
              </el-menu-item>
              <el-menu-item index="/profile/favorite">
                <el-icon><Star /></el-icon>
                <span>我的收藏</span>
              </el-menu-item>
              <el-menu-item index="/profile/coupons">
                <el-icon><Ticket /></el-icon>
                <span>我的优惠券</span>
              </el-menu-item>
              <el-menu-item index="/profile/redpackets">
                <el-icon><Present /></el-icon>
                <span>我的红包</span>
              </el-menu-item>
              <el-menu-item index="/profile/address">
                <el-icon><Location /></el-icon>
                <span>收货地址</span>
              </el-menu-item>
              <el-menu-item index="/profile/points">
                <el-icon><Coin /></el-icon>
                <span>积分等级</span>
              </el-menu-item>
              <el-menu-item index="/profile/messages">
                <el-icon><Bell /></el-icon>
                <span>消息通知</span>
                <el-badge
                  v-if="unreadCount > 0"
                  :value="unreadCount"
                  :max="99"
                  class="unread-badge"
                />
              </el-menu-item>
              <el-menu-item index="/profile/settings">
                <el-icon><Setting /></el-icon>
                <span>账号设置</span>
              </el-menu-item>
              <el-menu-item index="/profile/history">
                <el-icon><Clock /></el-icon>
                <span>浏览记录</span>
              </el-menu-item>
            </el-menu>
          </el-card>
        </el-col>

        <el-col :xs="24" :sm="16" :md="18">
          <router-view />
        </el-col>
      </el-row>
    </el-main>

    <!-- 头像上传对话框 -->
    <el-dialog v-model="showAvatarUpload" title="更换头像" width="400px">
      <el-upload
        class="avatar-uploader"
        action="#"
        :show-file-list="false"
        :before-upload="beforeAvatarUpload"
      >
        <img v-if="avatarUrl" :src="avatarUrl" class="avatar-preview" />
        <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
      </el-upload>
      <p class="upload-tip">支持 JPG、PNG 格式，大小不超过 500KB</p>
      <template #footer>
        <el-button @click="showAvatarUpload = false">取消</el-button>
        <el-button type="primary" @click="saveAvatar" :loading="savingAvatar">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { House, Document, Star, Ticket, Location, Coin, Bell, Camera, Plus, Setting, Clock, Present } from '@element-plus/icons-vue'
import AppHeader from '@/components/AppHeader.vue'
import { useUserStore } from '@/stores/user'
import { getPointsInfo } from '@/api/points'
import { getMessageList } from '@/api/message'
import { uploadAvatar } from '@/api/file'
import { updateUserInfo } from '@/api/user'

const route = useRoute()
const userStore = useUserStore()

// 当前激活的菜单
const activeMenu = computed(() => route.path)

// 用户等级
const userLevel = ref('')

// 未读消息数
const unreadCount = ref(0)

// 头像上传
const showAvatarUpload = ref(false)
const avatarUrl = ref('')
const avatarFile = ref<File | null>(null)
const savingAvatar = ref(false)

onMounted(() => {
  loadUserLevel()
  loadUnreadCount()
})

const loadUserLevel = async () => {
  try {
    const res = await getPointsInfo()
    userLevel.value = res.data?.level?.levelName || ''
  } catch (error) {
    console.error(error)
  }
}

const loadUnreadCount = async () => {
  try {
    const res = await getMessageList()
    unreadCount.value = (res.data?.records || []).filter((msg: any) => msg.isRead === 0).length
  } catch (error) {
    console.error(error)
  }
}

const beforeAvatarUpload = (file: File) => {
  const isImage = file.type === 'image/jpeg' || file.type === 'image/png'
  const isLt500K = file.size < 500 * 1024

  if (!isImage) {
    ElMessage.error('只能上传 JPG/PNG 格式的图片')
    return false
  }
  if (!isLt500K) {
    ElMessage.error('头像大小不能超过 500KB')
    return false
  }

  // 保存原始文件对象，用于后续上传
  avatarFile.value = file

  // 生成预览
  const reader = new FileReader()
  reader.onload = (e) => {
    avatarUrl.value = e.target?.result as string
  }
  reader.readAsDataURL(file)

  return false // 阻止自动上传
}

const saveAvatar = async () => {
  if (!avatarFile.value) {
    ElMessage.warning('请先选择头像')
    return
  }
  savingAvatar.value = true
  try {
    const res = await uploadAvatar(avatarFile.value)
    const uploadedUrl = res.data?.url
    if (!uploadedUrl) {
      throw new Error('上传返回的URL为空')
    }
    await updateUserInfo({ avatar: uploadedUrl })
    userStore.setUserInfo({
      ...userStore.userInfo,
      avatar: uploadedUrl
    })
    ElMessage.success('头像更新成功')
    showAvatarUpload.value = false
    // 重置状态
    avatarUrl.value = ''
    avatarFile.value = null
  } catch (error) {
    console.error(error)
    ElMessage.error('头像更新失败')
  } finally {
    savingAvatar.value = false
  }
}

</script>

<style scoped>
.profile-container {
  min-height: 100vh;
  background: #f5f5f5;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 30px;
}

.user-card {
  text-align: center;
  margin-bottom: 20px;
}

.avatar-wrapper {
  position: relative;
  display: inline-block;
  cursor: pointer;
}

.avatar-overlay {
  position: absolute;
  top: 0;
  left: 0;
  width: 80px;
  height: 80px;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  color: #fff;
  font-size: 12px;
  opacity: 0;
  transition: opacity 0.3s;
}

.avatar-wrapper:hover .avatar-overlay {
  opacity: 1;
}

.user-card h3 {
  margin: 15px 0 5px;
}

.user-card p {
  color: #999;
  font-size: 14px;
}

.menu-card {
  padding: 0;
}

.profile-menu {
  border-right: none;
}

.profile-menu .el-menu-item {
  height: 50px;
  line-height: 50px;
}

.unread-badge {
  margin-left: 8px;
}

.avatar-uploader {
  text-align: center;
}

.avatar-uploader-icon {
  font-size: 48px;
  color: #8c939d;
  width: 150px;
  height: 150px;
  line-height: 150px;
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
}

.avatar-preview {
  width: 150px;
  height: 150px;
  object-fit: cover;
  border-radius: 6px;
}

.upload-tip {
  text-align: center;
  color: #909399;
  font-size: 12px;
  margin-top: 10px;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .main-content {
    padding: 15px;
  }

  .user-card {
    margin-bottom: 15px;
  }

  .avatar-wrapper {
    width: 60px;
    height: 60px;
  }

  .avatar-overlay {
    width: 60px;
    height: 60px;
  }

  .profile-menu {
    display: flex;
    flex-wrap: wrap;
  }

  .profile-menu .el-menu-item {
    flex: 0 0 50%;
    height: 45px;
    line-height: 45px;
    text-align: center;
    border-bottom: 1px solid #f0f0f0;
  }

  .profile-menu .el-menu-item:nth-child(odd) {
    border-right: 1px solid #f0f0f0;
  }
}

@media (max-width: 480px) {
  .main-content {
    padding: 10px;
  }

  .user-card h3 {
    font-size: 16px;
  }

  .user-card p {
    font-size: 12px;
  }
}
</style>
