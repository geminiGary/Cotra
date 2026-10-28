<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageTrips, createTrip, updateTrip, deleteTrip } from '@/api/trip'
import { getRegionTree } from '@/api/location'
import { fmtTime } from '@/utils/format'

const router = useRouter()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const regionTree = ref([])
const dialogVisible = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formRef = ref()

const query = reactive({ page: 1, size: 8, keyword: '', dateRange: [], regionId: null })
const form = reactive({ title: '', visitTime: '', regionId: null, remark: '' })
const rules = {
  title: [{ required: true, message: '请输入旅行名称', trigger: 'blur' }],
  visitTime: [{ required: true, message: '请选择到访时间', trigger: 'change' }]
}

async function load() {
  loading.value = true
  try {
    const data = await pageTrips({
      page: query.page,
      size: query.size,
      keyword: query.keyword || undefined,
      startDate: query.dateRange?.[0] || undefined,
      endDate: query.dateRange?.[1] || undefined,
      regionId: query.regionId || undefined
    })
    list.value = data?.records || data?.list || (Array.isArray(data) ? data : [])
    total.value = data?.total ?? list.value.length
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  Object.assign(form, { title: '', visitTime: '', regionId: null, remark: '' })
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, { title: row.title, visitTime: row.visitTime, regionId: row.regionId, remark: row.remark })
  dialogVisible.value = true
}

async function submit() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (editingId.value) await updateTrip(editingId.value, form)
    else await createTrip(form)
    ElMessage.success('已保存')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`删除「${row.title}」及其游记、照片？`, '确认删除', { type: 'warning' })
  await deleteTrip(row.id)
  ElMessage.success('已删除')
  load()
}

function reset() {
  Object.assign(query, { page: 1, keyword: '', dateRange: [], regionId: null })
  load()
}

onMounted(async () => {
  load()
  regionTree.value = (await getRegionTree().catch(() => [])) || []
})
</script>

<template>
  <div>
    <el-card shadow="never" class="filter">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="旅行名称/备注" clearable
                    style="width: 170px" @keyup.enter="load" />
        </el-form-item>
        <el-form-item label="到访时间">
          <el-date-picker v-model="query.dateRange" type="daterange" value-format="YYYY-MM-DD"
                          start-placeholder="开始" end-placeholder="结束" style="width: 240px" />
        </el-form-item>
        <el-form-item label="地区">
          <el-tree-select v-model="query.regionId" :data="regionTree" check-strictly clearable
                          :props="{ label: 'name', value: 'id', children: 'children' }"
                          placeholder="全部地区" style="width: 180px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="bar">
          <span>共 {{ total }} 条旅行记录</span>
          <el-button type="primary" @click="openCreate">新增旅行</el-button>
        </div>
      </template>

      <el-table v-loading="loading" :data="list" row-key="id"
                @row-dblclick="(r) => router.push(`/trips/${r.id}`)">
        <el-table-column prop="title" label="旅行名称" min-width="160" />
        <el-table-column label="到访时间" width="180">
          <template #default="{ row }">{{ fmtTime(row.visitTime) }}</template>
        </el-table-column>
        <el-table-column prop="regionName" label="地区" width="140" />
        <el-table-column label="同伴" width="200">
          <template #default="{ row }">
            <el-tag v-for="c in (row.companions || [])" :key="c.id" size="small" style="margin-right: 4px">
              {{ c.nickname || c.name }}
            </el-tag>
            <span v-if="!(row.companions || []).length" class="muted">独自旅行</span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="router.push(`/trips/${row.id}`)">详情</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="还没有旅行记录，点右上角新增" />
        </template>
      </el-table>

      <el-pagination v-model:current-page="query.page" :page-size="query.size" :total="total"
                     layout="prev, pager, next" class="pager" @current-change="load" />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="editingId ? '编辑旅行' : '新增旅行'" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="旅行名称" prop="title">
          <el-input v-model="form.title" maxlength="60" />
        </el-form-item>
        <el-form-item label="到访时间" prop="visitTime">
          <el-date-picker v-model="form.visitTime" type="datetime"
                          value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="地区">
          <el-tree-select v-model="form.regionId" :data="regionTree" check-strictly
                          :props="{ label: 'name', value: 'id', children: 'children' }" style="width: 100%" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="200" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.filter { margin-bottom: 14px; }
.filter :deep(.el-form-item) { margin-bottom: 0; }
.bar { display: flex; justify-content: space-between; align-items: center; }
.pager { margin-top: 14px; justify-content: flex-end; }
</style>
