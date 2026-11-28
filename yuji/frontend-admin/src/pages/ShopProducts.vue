<template>
  <div>
    <div class="kpis">
      <div class="kpi">
        <p class="kpi-label">在售商品</p>
        <p class="kpi-num">{{ overview.activeProducts }}</p>
      </div>
      <div class="kpi">
        <p class="kpi-label">今日订单</p>
        <p class="kpi-num">{{ overview.todayOrders }}</p>
      </div>
      <div class="kpi">
        <p class="kpi-label">今日营收</p>
        <p class="kpi-num">¥{{ yuan(overview.todayRevenueCents) }}</p>
      </div>
      <div class="kpi warn">
        <p class="kpi-label">库存不足（&lt;10）</p>
        <p class="kpi-num">{{ overview.lowStockProducts }}</p>
      </div>
    </div>

    <div class="toolbar">
      <div class="filters">
        <el-input
          v-model="keyword"
          placeholder="搜索商品名 / 品牌"
          clearable
          style="width: 220px"
          @keyup.enter="load"
          @clear="load"
        />
        <el-select v-model="categoryId" placeholder="全部分类" clearable style="width: 150px" @change="load">
          <el-option v-for="c in categories" :key="c.id" :label="`${c.icon} ${c.name}`" :value="c.id" />
        </el-select>
        <el-button @click="load">查询</el-button>
      </div>
      <el-button type="primary" @click="openCreate">新增商品</el-button>
    </div>

    <el-table :data="products" v-loading="loading" stripe style="width: 100%">
      <el-table-column label="商品" min-width="260">
        <template #default="{ row }">
          <div class="product-cell">
            <span class="icon" :class="'tone-' + (row.tone || 'mint')">{{ row.icon }}</span>
            <div>
              <p class="name">{{ row.name }}</p>
              <p class="sub">{{ row.brand || '—' }} · {{ row.spec || '标准装' }}</p>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="categoryName" label="分类" width="100" />
      <el-table-column label="价格" width="130">
        <template #default="{ row }">
          <span class="price">¥{{ yuan(row.priceCents) }}</span>
          <span v-if="row.originalPriceCents" class="origin">¥{{ yuan(row.originalPriceCents) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="库存" width="90">
        <template #default="{ row }">
          <el-tag :type="row.stock < 10 ? 'danger' : 'info'" size="small" effect="plain">
            {{ row.stock }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="soldCount" label="已售" width="80" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" size="small">
            {{ row.status === 'ACTIVE' ? '在售' : '已下架' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link :type="row.status === 'ACTIVE' ? 'warning' : 'success'" @click="toggle(row)">
            {{ row.status === 'ACTIVE' ? '下架' : '上架' }}
          </el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialog" :title="form.id ? '编辑商品' : '新增商品'" width="680px">
      <el-form :model="form" label-width="92px">
        <el-row :gutter="12">
          <el-col :span="16">
            <el-form-item label="商品名称">
              <el-input v-model="form.name" placeholder="如 有机棉日用卫生巾 10 片" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="分类">
              <el-select v-model="form.categoryId" style="width: 100%">
                <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="一句话卖点">
          <el-input v-model="form.subtitle" maxlength="120" />
        </el-form-item>

        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="品牌"><el-input v-model="form.brand" /></el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="规格"><el-input v-model="form.spec" /></el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="单位"><el-input v-model="form.unit" placeholder="盒 / 包 / 件" /></el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="现价（元）">
              <el-input-number v-model="form.priceYuan" :min="0.01" :precision="2" :step="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="划线价">
              <el-input-number
                v-model="form.originalYuan"
                :min="0"
                :precision="2"
                :step="1"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="库存">
              <el-input-number v-model="form.stock" :min="0" :step="10" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="图标">
              <el-input v-model="form.icon" maxlength="4" placeholder="emoji" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="配色">
              <el-select v-model="form.tone" style="width: 100%">
                <el-option label="鼠尾草绿" value="mint" />
                <el-option label="柔粉" value="pink" />
                <el-option label="暖砂" value="amber" />
                <el-option label="雾蓝" value="blue" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="排序">
              <el-input-number v-model="form.sortNo" :min="0" :step="1" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="标签">
          <el-input v-model="form.tags" placeholder="逗号分隔，如 纯棉,无香精,日用" />
        </el-form-item>
        <el-form-item label="商品说明">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="600" show-word-limit />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio value="ACTIVE">在售</el-radio>
            <el-radio value="OFF_SHELF">下架</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { delData, getData, postData, putData } from '../api'

interface Category {
  id: number
  name: string
  icon: string
}

interface Product {
  id: number
  categoryId: number
  categoryName: string
  name: string
  subtitle?: string
  brand?: string
  spec?: string
  unit?: string
  priceCents: number
  originalPriceCents?: number
  stock: number
  soldCount: number
  icon: string
  tone: string
  tags: string[]
  description?: string
  status: string
  sortNo: number
}

interface Overview {
  todayOrders: number
  todayRevenueCents: number
  pendingOrders: number
  lowStockProducts: number
  activeProducts: number
  totalOrders: number
}

interface ProductForm {
  id?: number
  name: string
  categoryId?: number
  subtitle: string
  brand: string
  spec: string
  unit: string
  priceYuan: number
  originalYuan: number
  stock: number
  icon: string
  tone: string
  tags: string
  description: string
  status: string
  sortNo: number
}

const products = ref<Product[]>([])
const categories = ref<Category[]>([])
const overview = reactive<Overview>({
  todayOrders: 0,
  todayRevenueCents: 0,
  pendingOrders: 0,
  lowStockProducts: 0,
  activeProducts: 0,
  totalOrders: 0,
})
const keyword = ref('')
const categoryId = ref<number | undefined>()
const loading = ref(false)
const saving = ref(false)
const dialog = ref(false)

const form = reactive<ProductForm>({
  name: '',
  categoryId: undefined,
  subtitle: '',
  brand: '',
  spec: '',
  unit: '',
  priceYuan: 0,
  originalYuan: 0,
  stock: 0,
  icon: '🛍️',
  tone: 'mint',
  tags: '',
  description: '',
  status: 'ACTIVE',
  sortNo: 0,
})

function yuan(cents?: number) {
  return ((cents || 0) / 100).toFixed(2)
}

async function load() {
  loading.value = true
  try {
    products.value = await getData<Product[]>('/admin/shop/products', {
      keyword: keyword.value.trim() || undefined,
      categoryId: categoryId.value,
    })
  } finally {
    loading.value = false
  }
}

async function loadOverview() {
  Object.assign(await getData<Overview>('/admin/shop/overview'), overview)
}

function resetForm() {
  Object.assign(form, {
    id: undefined,
    name: '',
    categoryId: categories.value[0]?.id,
    subtitle: '',
    brand: '',
    spec: '',
    unit: '',
    priceYuan: 0,
    originalYuan: 0,
    stock: 0,
    icon: '🛍️',
    tone: 'mint',
    tags: '',
    description: '',
    status: 'ACTIVE',
    sortNo: 0,
  })
}

function openCreate() {
  resetForm()
  dialog.value = true
}

function openEdit(row: Product) {
  Object.assign(form, {
    id: row.id,
    name: row.name,
    categoryId: row.categoryId,
    subtitle: row.subtitle || '',
    brand: row.brand || '',
    spec: row.spec || '',
    unit: row.unit || '',
    priceYuan: row.priceCents / 100,
    originalYuan: (row.originalPriceCents || 0) / 100,
    stock: row.stock,
    icon: row.icon,
    tone: row.tone || 'mint',
    tags: (row.tags || []).join(','),
    description: row.description || '',
    status: row.status,
    sortNo: row.sortNo || 0,
  })
  dialog.value = true
}

function payloadOf(row: Product, status: string) {
  return {
    name: row.name,
    categoryId: row.categoryId,
    subtitle: row.subtitle || undefined,
    brand: row.brand || undefined,
    spec: row.spec || undefined,
    unit: row.unit || undefined,
    priceCents: row.priceCents,
    originalPriceCents: row.originalPriceCents || undefined,
    stock: row.stock,
    icon: row.icon,
    tone: row.tone,
    tags: (row.tags || []).join(',') || undefined,
    description: row.description || undefined,
    status,
    sortNo: row.sortNo || 0,
  }
}

async function save() {
  if (!form.name.trim()) {
    ElMessage.warning('请填写商品名称')
    return
  }
  if (!form.categoryId) {
    ElMessage.warning('请选择分类')
    return
  }
  saving.value = true
  try {
    const payload = {
      name: form.name.trim(),
      categoryId: form.categoryId,
      subtitle: form.subtitle || undefined,
      brand: form.brand || undefined,
      spec: form.spec || undefined,
      unit: form.unit || undefined,
      priceCents: Math.round(form.priceYuan * 100),
      originalPriceCents: form.originalYuan ? Math.round(form.originalYuan * 100) : undefined,
      stock: form.stock,
      icon: form.icon || '🛍️',
      tone: form.tone,
      tags: form.tags || undefined,
      description: form.description || undefined,
      status: form.status,
      sortNo: form.sortNo,
    }
    if (form.id) {
      await putData(`/admin/shop/products/${form.id}`, payload)
    } else {
      await postData('/admin/shop/products', payload)
    }
    ElMessage.success('已保存')
    dialog.value = false
    await Promise.all([load(), loadOverview()])
  } finally {
    saving.value = false
  }
}

async function toggle(row: Product) {
  const next = row.status === 'ACTIVE' ? 'OFF_SHELF' : 'ACTIVE'
  await putData(`/admin/shop/products/${row.id}`, payloadOf(row, next))
  ElMessage.success(next === 'ACTIVE' ? '已上架' : '已下架')
  await Promise.all([load(), loadOverview()])
}

async function remove(row: Product) {
  await ElMessageBox.confirm(`删除后「${row.name}」将不再出现在商城，历史订单不受影响。`, '确认删除', {
    type: 'warning',
  })
  await delData(`/admin/shop/products/${row.id}`)
  ElMessage.success('已删除')
  await Promise.all([load(), loadOverview()])
}

onMounted(async () => {
  categories.value = await getData<Category[]>('/shop/categories').catch(() => [])
  await Promise.all([load(), loadOverview()])
})
</script>

<style scoped>
.kpis {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  margin-bottom: 16px;
}
.kpi {
  background: #fff;
  border-radius: 12px;
  padding: 16px 18px;
  border: 1px solid #eef0ee;
}
.kpi.warn {
  background: #fdf8f1;
  border-color: #f3e6d3;
}
.kpi-label {
  margin: 0;
  font-size: 11px;
  color: #9aa09a;
}
.kpi-num {
  margin: 8px 0 0;
  font-size: 24px;
  font-weight: 700;
  color: #41603f;
}
.kpi.warn .kpi-num {
  color: #b58243;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}
.filters {
  display: flex;
  gap: 10px;
}
.product-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}
.icon {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
}
.tone-mint {
  background: #eef6ea;
}
.tone-pink {
  background: #fbf0f2;
}
.tone-amber {
  background: #fdf5e8;
}
.tone-blue {
  background: #eef4f8;
}
.product-cell .name {
  margin: 0 0 3px;
  font-size: 13px;
  font-weight: 500;
  color: #303133;
}
.product-cell .sub {
  margin: 0;
  font-size: 11px;
  color: #b3b3b3;
}
.price {
  font-size: 13px;
  font-weight: 600;
  color: #b0605f;
}
.origin {
  margin-left: 6px;
  font-size: 11px;
  color: #c4c4c4;
  text-decoration: line-through;
}
</style>
