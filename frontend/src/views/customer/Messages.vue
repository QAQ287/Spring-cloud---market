<template>
  <div class="messages-container">
    <div class="messages-header">
      <h3>消息通知</h3>
      <div class="header-actions">
        <el-select v-model="currentType" placeholder="全部类型" clearable size="small" style="width: 120px" @change="handleTypeChange">
          <el-option label="全部" :value="undefined" />
          <el-option label="系统通知" :value="0" />
          <el-option label="订单消息" :value="1" />
          <el-option label="促销活动" :value="2" />
          <el-option label="互动消息" :value="3" />
        </el-select>
        <el-button type="primary" link @click="markAllRead" :disabled="unreadCount === 0">全部标为已读</el-button>
      </div>
    </div>

    <!-- 消息列表 -->
    <div class="message-list" v-loading="loading">
      <el-card
        v-for="msg in messages"
        :key="msg.id"
        class="message-card"
        :class="{ unread: msg.isRead === 0 }"
      >
        <div class="message-header">
          <div class="message-title">
            <el-tag :type="getTypeTagType(msg.type)" size="small">{{ getTypeName(msg.type) }}</el-tag>
            <h4>{{ msg.title }}</h4>
          </div>
          <el-tag v-if="msg.isRead === 0" type="danger" size="small">未读</el-tag>
        </div>
        <p class="message-content">{{ msg.content }}</p>
        <div class="message-footer">
          <span class="message-time">{{ msg.createTime }}</span>
          <div class="message-btns">
            <el-button
              v-if="msg.linkUrl"
              type="primary"
              link
              @click="goToLink(msg)"
            >
              查看详情
            </el-button>
            <el-button v-if="msg.isRead === 0" type="primary" link @click="markRead(msg.id)">标为已读</el-button>
            <el-popconfirm
              title="确定要删除该消息吗？"
              @confirm="deleteMsg(msg.id)"
              confirm-button-text="确定"
              cancel-button-text="取消"
            >
              <template #reference>
                <el-button type="danger" link>删除</el-button>
              </template>
            </el-popconfirm>
          </div>
        </div>
      </el-card>

      <el-empty v-if="!loading && messages.length === 0" description="暂无消息" />
    </div>

    <!-- 分页 -->
    <el-pagination
      v-if="total > pageSize"
      class="pagination"
      background
      layout="prev, pager, next, total"
      :total="total"
      :page-size="pageSize"
      :current-page="currentPage"
      @current-change="handlePageChange"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getMessageList, markAsRead, markAllAsRead, deleteMessage, getUnreadCount } from '@/api/message'

const router = useRouter()

const messages = ref<any[]>([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const currentType = ref<number | undefined>(undefined)
const unreadCount = ref(0)

onMounted(() => {
  loadMessages()
  loadUnreadCount()
})

const loadMessages = async () => {
  loading.value = true
  try {
    const res = await getMessageList(currentPage.value, pageSize.value, currentType.value)
    messages.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const loadUnreadCount = async () => {
  try {
    const res = await getUnreadCount()
    unreadCount.value = res.data || 0
  } catch (error) {
    console.error(error)
  }
}

const handleTypeChange = () => {
  currentPage.value = 1
  loadMessages()
}

const handlePageChange = (page: number) => {
  currentPage.value = page
  loadMessages()
}

const markRead = async (id: number) => {
  try {
    await markAsRead(id)
    ElMessage.success('已标为已读')
    loadMessages()
    loadUnreadCount()
  } catch (error) {
    console.error(error)
  }
}

const markAllRead = async () => {
  try {
    await markAllAsRead()
    ElMessage.success('全部已读')
    loadMessages()
    loadUnreadCount()
  } catch (error) {
    console.error(error)
  }
}

const deleteMsg = async (id: number) => {
  try {
    await deleteMessage(id)
    ElMessage.success('删除成功')
    loadMessages()
  } catch (error) {
    console.error(error)
  }
}

const goToLink = (msg: any) => {
  // 先标为已读
  if (msg.isRead === 0) {
    markAsRead(msg.id)
  }
  router.push(msg.linkUrl)
}

const getTypeName = (type: number) => {
  const names: Record<number, string> = {
    0: '系统通知',
    1: '订单消息',
    2: '促销活动',
    3: '互动消息'
  }
  return names[type] || '其他'
}

const getTypeTagType = (type: number) => {
  const types: Record<number, string> = {
    0: 'info',
    1: 'primary',
    2: 'warning',
    3: 'success'
  }
  return types[type] || 'info'
}
</script>

<style scoped>
.messages-container {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
  min-height: 400px;
}

.messages-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.messages-header h3 {
  margin: 0;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 15px;
}

.message-list {
  min-height: 300px;
}

.message-card {
  margin-bottom: 15px;
}

.message-card.unread {
  border-left: 4px solid #ff4d4f;
  background: #fafafa;
}

.message-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.message-title {
  display: flex;
  align-items: center;
  gap: 10px;
}

.message-title h4 {
  margin: 0;
  font-size: 15px;
}

.message-content {
  color: #666;
  line-height: 1.6;
  margin: 0;
}

.message-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 15px;
}

.message-time {
  color: #999;
  font-size: 12px;
}

.message-btns {
  display: flex;
  gap: 10px;
}

.pagination {
  margin-top: 20px;
  justify-content: center;
}
</style>
