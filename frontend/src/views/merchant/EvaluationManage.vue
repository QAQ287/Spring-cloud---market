<template>
  <div class="evaluation-manage">
    <el-card>
      <el-tabs v-model="activeTab" @tab-change="loadData">
        <el-tab-pane label="全部评价" name="all" />
        <el-tab-pane label="好评" name="good" />
        <el-tab-pane label="差评" name="bad" />
        <el-tab-pane label="已回复" name="replied" />
      </el-tabs>

      <el-table :data="evaluations" border stripe v-loading="loading">
        <el-table-column label="商品" min-width="200">
          <template #default="{ row }">
            <div class="eval-product">
              <el-image :src="row.productImage" style="width:44px;height:44px;" fit="cover" />
              <span>{{ row.productName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="用户" width="120">
          <template #default="{ row }">
            {{ row.nickname || '匿名用户' }}
          </template>
        </el-table-column>
        <el-table-column label="评分" width="120">
          <template #default="{ row }">
            <el-rate :model-value="row.score" disabled size="small" />
          </template>
        </el-table-column>
        <el-table-column prop="content" label="评价内容" min-width="200" show-overflow-tooltip />
        <el-table-column label="商家回复" min-width="180">
          <template #default="{ row }">
            <span v-if="row.replyContent" style="color:#67c23a;">{{ row.replyContent }}</span>
            <span v-else style="color:#c0c4cc;">未回复</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="评价时间" width="160" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!row.replyContent" link type="primary" size="small" @click="openReply(row)">回复</el-button>
            <el-button v-else link type="warning" size="small" @click="openReply(row)">修改回复</el-button>
            <el-button v-if="row.score <= 2" link type="danger" size="small" @click="openAppeal(row)">申诉</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="page" v-model:page-size="size" :total="total"
          :page-sizes="[10,20,50]" layout="total,sizes,prev,pager,next"
          @current-change="loadData" @size-change="loadData"
        />
      </div>
    </el-card>

    <!-- 回复对话框 -->
    <el-dialog v-model="showReply" title="回复评价" width="500px">
      <el-input v-model="replyContent" type="textarea" :rows="4" placeholder="回复内容将公开显示" maxlength="500" show-word-limit />
      <template #footer>
        <el-button @click="showReply = false">取消</el-button>
        <el-button type="primary" @click="submitReply" :loading="replying">提交回复</el-button>
      </template>
    </el-dialog>

    <!-- 申诉对话框 -->
    <el-dialog v-model="showAppeal" title="申诉恶意评价" width="500px">
      <el-form label-width="100px">
        <el-form-item label="申诉理由">
          <el-input v-model="appealReason" type="textarea" :rows="4" placeholder="请说明申诉理由" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAppeal = false">取消</el-button>
        <el-button type="danger" @click="submitAppeal" :loading="appealing">提交申诉</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const replying = ref(false)
const appealing = ref(false)
const activeTab = ref('all')
const evaluations = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const showReply = ref(false)
const showAppeal = ref(false)
const currentId = ref<number | null>(null)
const replyContent = ref('')
const appealReason = ref('')

const loadData = async () => {
  loading.value = true
  try {
    const params: any = { page: page.value, size: size.value }
    if (activeTab.value === 'good') { params.minScore = 4 }
    else if (activeTab.value === 'bad') { params.maxScore = 2 }
    else if (activeTab.value === 'replied') { params.replied = true }
    const res = await request({ url: '/product/evaluation/store', method: 'get', params })
    const d = (res as any)?.data || res
    evaluations.value = d?.records || []
    total.value = d?.total || 0
  } catch (e) { console.error(e) }
  finally { loading.value = false }
}

const openReply = (row: any) => {
  currentId.value = row.id
  replyContent.value = row.replyContent || ''
  showReply.value = true
}

const submitReply = async () => {
  replying.value = true
  try {
    await request({ url: `/product/evaluation/reply/${currentId.value}`, method: 'put', data: { content: replyContent.value } })
    ElMessage.success('回复成功')
    showReply.value = false
    loadData()
  } catch (e) { console.error(e) }
  finally { replying.value = false }
}

const openAppeal = (row: any) => {
  currentId.value = row.id
  appealReason.value = ''
  showAppeal.value = true
}

const submitAppeal = async () => {
  appealing.value = true
  try {
    await request({ url: `/product/evaluation/appeal/${currentId.value}`, method: 'post', params: { reason: appealReason.value } })
    ElMessage.success('申诉已提交')
    showAppeal.value = false
  } catch (e) { console.error(e) }
  finally { appealing.value = false }
}

import { onMounted } from 'vue'
onMounted(() => loadData())
</script>

<style scoped>
.eval-product { display: flex; align-items: center; gap: 10px; }
.pagination { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
