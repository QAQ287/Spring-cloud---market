<template>
  <div class="address-manage-container">
    <h3>收货地址管理</h3>

    <el-card>
      <template #header>
        <div class="card-header">
          <span>我的收货地址（{{ addressList.length }}/5）</span>
          <el-button type="primary" @click="openAddDialog" :disabled="addressList.length >= 5">新增地址</el-button>
        </div>
      </template>

      <el-table :data="addressList" v-loading="loading" style="width: 100%">
        <el-table-column prop="receiverName" label="收货人" width="100" />
        <el-table-column prop="receiverPhone" label="手机号" width="130" />
        <el-table-column label="所在地区" min-width="200">
          <template #default="{ row }">
            {{ row.province }}{{ row.city }}{{ row.district }}
          </template>
        </el-table-column>
        <el-table-column prop="detailAddress" label="详细地址" min-width="200" />
        <el-table-column label="默认地址" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.isDefault === 1" type="success">默认</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEditDialog(row)">编辑</el-button>
            <el-button type="primary" link @click="setDefault(row)" v-if="row.isDefault !== 1">设为默认</el-button>
            <el-popconfirm
              title="确定要删除该地址吗？"
              @confirm="handleDelete(row.id)"
              confirm-button-text="确定"
              cancel-button-text="取消"
            >
              <template #reference>
                <el-button type="danger" link>删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!loading && addressList.length === 0" description="暂无收货地址">
        <el-button type="primary" @click="openAddDialog">添加地址</el-button>
      </el-empty>
    </el-card>

    <!-- 地址表单对话框 -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑地址' : '新增地址'" width="550px">
      <el-form :model="form" :rules="formRules" ref="formRef" label-width="90px">
        <el-form-item label="收货人" prop="receiverName">
          <el-input v-model="form.receiverName" placeholder="请输入收货人姓名" maxlength="20" />
        </el-form-item>
        <el-form-item label="手机号" prop="receiverPhone">
          <el-input
            v-model="form.receiverPhone"
            placeholder="请输入手机号"
            maxlength="11"
          />
        </el-form-item>
        <el-form-item label="所在地区" prop="region">
          <el-cascader
            v-model="form.region"
            :options="regionOptions"
            :props="cascaderProps"
            placeholder="请选择省/市/区"
            style="width: 100%"
            clearable
          />
        </el-form-item>
        <el-form-item label="详细地址" prop="detailAddress">
          <el-input
            v-model="form.detailAddress"
            type="textarea"
            :rows="2"
            placeholder="街道、门牌号等（5-100字）"
            maxlength="100"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="设为默认">
          <el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveAddress" :loading="saving">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAddressList, addAddress, updateAddress, deleteAddress } from '@/api/address'

// 省市区数据（简化版，实际项目中应从后端获取完整数据）
const regionOptions = [
  {
    value: '北京市',
    label: '北京市',
    children: [
      {
        value: '北京市',
        label: '北京市',
        children: [
          { value: '东城区', label: '东城区' },
          { value: '西城区', label: '西城区' },
          { value: '朝阳区', label: '朝阳区' },
          { value: '丰台区', label: '丰台区' },
          { value: '海淀区', label: '海淀区' }
        ]
      }
    ]
  },
  {
    value: '上海市',
    label: '上海市',
    children: [
      {
        value: '上海市',
        label: '上海市',
        children: [
          { value: '黄浦区', label: '黄浦区' },
          { value: '徐汇区', label: '徐汇区' },
          { value: '长宁区', label: '长宁区' },
          { value: '静安区', label: '静安区' },
          { value: '普陀区', label: '普陀区' }
        ]
      }
    ]
  },
  {
    value: '广东省',
    label: '广东省',
    children: [
      {
        value: '广州市',
        label: '广州市',
        children: [
          { value: '天河区', label: '天河区' },
          { value: '越秀区', label: '越秀区' },
          { value: '海珠区', label: '海珠区' },
          { value: '白云区', label: '白云区' }
        ]
      },
      {
        value: '深圳市',
        label: '深圳市',
        children: [
          { value: '福田区', label: '福田区' },
          { value: '南山区', label: '南山区' },
          { value: '宝安区', label: '宝安区' },
          { value: '龙岗区', label: '龙岗区' }
        ]
      }
    ]
  },
  {
    value: '浙江省',
    label: '浙江省',
    children: [
      {
        value: '杭州市',
        label: '杭州市',
        children: [
          { value: '西湖区', label: '西湖区' },
          { value: '上城区', label: '上城区' },
          { value: '拱墅区', label: '拱墅区' },
          { value: '滨江区', label: '滨江区' }
        ]
      },
      {
        value: '宁波市',
        label: '宁波市',
        children: [
          { value: '海曙区', label: '海曙区' },
          { value: '江北区', label: '江北区' },
          { value: '鄞州区', label: '鄞州区' }
        ]
      }
    ]
  },
  {
    value: '江苏省',
    label: '江苏省',
    children: [
      {
        value: '南京市',
        label: '南京市',
        children: [
          { value: '玄武区', label: '玄武区' },
          { value: '秦淮区', label: '秦淮区' },
          { value: '建邺区', label: '建邺区' },
          { value: '鼓楼区', label: '鼓楼区' }
        ]
      },
      {
        value: '苏州市',
        label: '苏州市',
        children: [
          { value: '姑苏区', label: '姑苏区' },
          { value: '虎丘区', label: '虎丘区' },
          { value: '吴中区', label: '吴中区' }
        ]
      }
    ]
  }
]

const cascaderProps = {
  expandTrigger: 'hover' as const
}

const addressList = ref<any[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const isEdit = ref(false)
const formRef = ref()

const form = reactive({
  id: undefined as number | undefined,
  receiverName: '',
  receiverPhone: '',
  region: [] as string[],
  province: '',
  city: '',
  district: '',
  detailAddress: '',
  isDefault: 0
})

// 手机号校验
const phoneValidator = (_rule: any, value: string, callback: any) => {
  if (!value) {
    callback(new Error('请输入手机号'))
  } else if (!/^1[3-9]\d{9}$/.test(value)) {
    callback(new Error('请输入正确的手机号'))
  } else {
    callback()
  }
}

// 地区校验
const regionValidator = (_rule: any, value: string[], callback: any) => {
  if (!value || value.length !== 3) {
    callback(new Error('请选择完整的省/市/区'))
  } else {
    callback()
  }
}

// 详细地址校验
const detailValidator = (_rule: any, value: string, callback: any) => {
  if (!value) {
    callback(new Error('请输入详细地址'))
  } else if (value.length < 5) {
    callback(new Error('详细地址至少5个字'))
  } else {
    callback()
  }
}

const formRules = {
  receiverName: [
    { required: true, message: '请输入收货人姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度为2-20个字符', trigger: 'blur' }
  ],
  receiverPhone: [
    { required: true, validator: phoneValidator, trigger: 'blur' }
  ],
  region: [
    { required: true, validator: regionValidator, trigger: 'change' }
  ],
  detailAddress: [
    { required: true, validator: detailValidator, trigger: 'blur' }
  ]
}

onMounted(() => {
  loadAddressList()
})

const loadAddressList = async () => {
  loading.value = true
  try {
    const res = await getAddressList()
    addressList.value = res.data || []
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const resetForm = () => {
  form.id = undefined
  form.receiverName = ''
  form.receiverPhone = ''
  form.region = []
  form.province = ''
  form.city = ''
  form.district = ''
  form.detailAddress = ''
  form.isDefault = 0
  formRef.value?.resetFields()
}

const openAddDialog = () => {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

const openEditDialog = (row: any) => {
  isEdit.value = true
  form.id = row.id
  form.receiverName = row.receiverName
  form.receiverPhone = row.receiverPhone
  form.region = [row.province, row.city, row.district]
  form.province = row.province
  form.city = row.city
  form.district = row.district
  form.detailAddress = row.detailAddress
  form.isDefault = row.isDefault
  dialogVisible.value = true
}

const saveAddress = async () => {
  try {
    await formRef.value?.validate()
  } catch {
    return
  }

  saving.value = true
  try {
    // 从级联选择器获取省市区
    const [province, city, district] = form.region

    const data = {
      receiverName: form.receiverName,
      receiverPhone: form.receiverPhone,
      province,
      city,
      district,
      detailAddress: form.detailAddress,
      isDefault: form.isDefault
    }

    if (isEdit.value && form.id) {
      await updateAddress({ ...data, id: form.id })
      ElMessage.success('地址更新成功')
    } else {
      await addAddress(data)
      ElMessage.success('地址添加成功')
    }
    dialogVisible.value = false
    resetForm()
    await loadAddressList()
  } catch (error) {
    console.error(error)
  } finally {
    saving.value = false
  }
}

const setDefault = async (row: any) => {
  try {
    await updateAddress({
      id: row.id,
      receiverName: row.receiverName,
      receiverPhone: row.receiverPhone,
      province: row.province,
      city: row.city,
      district: row.district,
      detailAddress: row.detailAddress,
      isDefault: 1
    })
    ElMessage.success('已设为默认地址')
    await loadAddressList()
  } catch (error) {
    console.error(error)
  }
}

const handleDelete = async (id: number) => {
  try {
    await deleteAddress(id)
    ElMessage.success('删除成功')
    loadAddressList()
  } catch (error) {
    console.error(error)
  }
}
</script>

<style scoped>
.address-manage-container {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
  min-height: 400px;
}

.address-manage-container h3 {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
