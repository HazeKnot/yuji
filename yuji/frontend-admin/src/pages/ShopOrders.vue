<template>
  <div>
    <div class="kpis">
      <div class="kpi">
        <p class="kpi-label">今日订单</p>
        <p class="kpi-num">{{ overview.todayOrders }}</p>
      </div>
      <div class="kpi">
        <p class="kpi-label">今日营收</p>
        <p class="kpi-num">¥{{ yuan(overview.todayRevenueCents) }}</p>
      </div>
      <div class="kpi warn">
        <p class="kpi-label">待处理（待支付 / 备货 / 拣货）</p>
        <p class="kpi-num">{{ overview.pendingOrders }}</p>
      </div>
      <div class="kpi">
        <p class="kpi-label">历史订单</p>
        <p class="kpi-num">{{ overview.totalOrders }}</p>
      </div>
    </div>

    <div class="toolbar">
      <div class="filters">
        <el-select v-model="status" placeholder="全部状态" clearable style="width: 180px" @change="reload">
          <el-option label="待支付" value="PENDING_PAY" />
          <el-option label="备货中（含拣货）" value="PAID,PICKING" />
          <el-option label="配送中" value="DELIVERING" />
          <el-option label="已完成" value="COMPLETED" />
          <el-option label="已取消" value="CANCELLED" />
        </el-select>
        <el-button @click="reload">刷新</el-button>
      </div>
      <span class="hint">订单含收货信息，仅平台运营可见，机构租户不可访问。</span>
    </div>

    <el-table :data="orders" v-loading="loading" stripe style="width: 100%">
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="expand">
            <div class="expand-block">
              <p class="expand-title">配送信息</p>
              <p>{{ row.receiver }} · {{ row.phone }}</p>
              <p class="muted">{{ row.addressText }}</p>
              <p class="muted">时段：{{ row.deliverySlot }}<span v-if="row.remark">　备注：{{ row.remark }}</span></p>
            </div>
            <div class="expand-block">
              <p class="expand-title">商品明细</p>
              <div v-for="i in row.items" :key="i.productId" class="item-row">
                <span class="item-icon">{{ i.icon }}</span>
                <span class="item-name">{{ i.name }}<em>{{ i.spec || '' }} × {{ i.quantity }}</em></span>
                <span class="item-price">¥{{ yuan(i.subtotalCents) }}</span>
              </div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="订单" min-width="220">
        <template #default="{ row }">
          <p class="order-no">{{ row.orderNo }}</p>
          <p class="order-sub">{{ row.createdAt?.replace('T', ' ').slice(0, 16) }} · 共 {{ row.itemCount }} 件</p>
        </template>
      </el-table-column>
      <el-table-column label="收货人" width="150">
        <template #default="{ row }">
          <p class="receiver">{{ row.receiver }}</p>
          <p class="order-sub">{{ row.phone }}</p>
        </template>
      </el-table-column>
      <el-table-column label="金额" width="110">
        <template #default="{ row }">
          <span class="price">¥{{ yuan(row.payableCents) }}</span>
          <p class="order-sub">{{ row.deliveryFeeCents ? '含配送费' : '免配送费' }}</p>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="tagType(row.status)" size="small">{{ row.statusLabel }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="nextTarget(row.status)"
            link
            type="primary"
            @click="advance(row, nextTarget(row.status))"
          >
            {{ nextLabel(row.status) }}
          </el-button>
          <el-button v-if="canCancel(row.status)" link type="danger" @click="cancel(row)">取消</el-button>
          <span v-if="!nextTarget(row.status) && !canCancel(row.status)" class="order-sub">已结束</span>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <span class="total">共 {{ total }} 条</span>
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        layout="prev, pager, next"
        background
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getData, putData } from '../api'

interface OrderItem {
  productId: number
  name: string
  spec?: string
  icon: string
  quantity: number
  subtotalCents: number
}

interface Order {
  id: number
  orderNo: string
  status: string
  statusLabel: string
  receiver: string
  phone: string
  addressText: string
  deliverySlot: string
  remark?: string
  payableCents: number
  deliveryFeeCents: number
  itemCount: number
  createdAt: string
  items: OrderItem[]
}

interface Overview {
  todayOrders: number
  todayRevenueCents: number
  pendingOrders: number
  lowStockProducts: number
  activeProducts: number
  totalOrders: number
}

const orders = ref<Order[]>([])
const overview = reactive<Overview>({
  todayOrders: 0,
  todayRevenueCents: 0,
  pendingOrders: 0,
  lowStockProducts: 0,
  activeProducts: 0,
  totalOrders: 0,
})
const status = ref('')
const page = ref(1)
const size = 10
const total = ref(0)
const loading = ref(false)

function yuan(cents?: number) {
  return ((cents || 0) / 100).toFixed(2)
}

function tagType(value: string) {
  switch (value) {
    case 'PENDING_PAY':
      return 'warning'
    case 'PAID':
    case 'PICKING':
      return 'primary'
    case 'DELIVERING':
      return 'success'
    case 'CANCELLED':
      return 'danger'
    default:
      return 'info'
  }
}

function nextTarget(value: string): string {
  if (value === 'PAID') return 'PICKING'
  if (value === 'PICKING') return 'DELIVERING'
  if (value === 'DELIVERING') return 'COMPLETED'
  return ''
}

function nextLabel(value: string) {
  if (value === 'PAID') return '开始拣货'
  if (value === 'PICKING') return '交给骑手'
  if (value === 'DELIVERING') return '标记送达'
  return ''
}

function canCancel(value: string) {
  return value === 'PENDING_PAY' || value === 'PAID' || value === 'PICKING'
}

async function load() {
  loading.value = true
  try {
    const data = await getData<{ records: Order[]; total: number }>('/admin/shop/orders', {
      status: status.value || undefined,
      page: page.value,
      size,
    })
    orders.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function loadOverview() {
  Object.assign(await getData<Overview>('/admin/shop/overview'), overview)
}

function reload() {
  page.value = 1
  load()
}

async function advance(order: Order, target: string) {
  await ElMessageBox.confirm(
    `订单 ${order.orderNo} 将流转为「${statusLabel(target)}」。`,
    '确认推进',
    { type: 'info' },
  )
  await putData(`/admin/shop/orders/${order.id}/status`, { status: target })
  ElMessage.success('状态已更新')
  await Promise.all([load(), loadOverview()])
}

async function cancel(order: Order) {
  await ElMessageBox.confirm(
    `取消后「${order.orderNo}」的商品库存会归还，确定取消吗？`,
    '取消订单',
    { type: 'warning' },
  )
  await putData(`/admin/shop/orders/${order.id}/status`, { status: 'CANCELLED' })
  ElMessage.success('订单已取消')
  await Promise.all([load(), loadOverview()])
}

function statusLabel(value: string) {
  return (
    {
      PICKING: '拣货中',
      DELIVERING: '配送中',
      COMPLETED: '已完成',
    }[value] || value
  )
}

onMounted(() => {
  load()
  loadOverview()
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
.hint {
  font-size: 11px;
  color: #b3b3b3;
}
.order-no {
  margin: 0 0 3px;
  font-size: 12px;
  color: #303133;
  font-weight: 500;
}
.order-sub {
  margin: 0;
  font-size: 11px;
  color: #b3b3b3;
}
.receiver {
  margin: 0 0 3px;
  font-size: 13px;
  color: #303133;
}
.price {
  font-size: 13px;
  font-weight: 600;
  color: #b0605f;
}
.expand {
  display: flex;
  gap: 40px;
  padding: 6px 40px;
}
.expand-block {
  flex: 1;
}
.expand-title {
  margin: 0 0 8px;
  font-size: 12px;
  font-weight: 600;
  color: #606266;
}
.expand-block p {
  margin: 4px 0;
  font-size: 12px;
  color: #303133;
}
.expand-block .muted {
  color: #909399;
}
.item-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 0;
  font-size: 12px;
}
.item-icon {
  font-size: 16px;
}
.item-name {
  flex: 1;
  color: #303133;
}
.item-name em {
  margin-left: 6px;
  font-style: normal;
  font-size: 11px;
  color: #b3b3b3;
}
.item-price {
  color: #909399;
}
.pager {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 16px;
}
.total {
  font-size: 12px;
  color: #909399;
}
</style>
