<template>
  <div class="page-secondary orders-page">
    <van-nav-bar title="我的订单" left-arrow @click-left="$router.back()">
      <template #right>
        <van-icon name="shop-o" size="20" color="#41603f" @click="$router.push('/shop')" />
      </template>
    </van-nav-bar>

    <van-tabs v-model:active="active" color="#557850" title-active-color="#41603f" @change="onTabChange">
      <van-tab v-for="tab in tabs" :key="tab.label" :title="tab.label" />
    </van-tabs>

    <div v-if="orders.length" class="list">
      <div v-for="o in orders" :key="o.id" class="card order" @click="goDetail(o.id)">
        <div class="order-head">
          <span class="no">{{ o.orderNo }}</span>
          <span class="status" :class="statusClass(o.status)">{{ o.statusLabel }}</span>
        </div>

        <div class="order-items">
          <div v-for="i in o.items.slice(0, 3)" :key="i.productId" class="order-item">
            <span class="thumb" :style="toneStyle(i.tone)">{{ i.icon }}</span>
            <div class="item-main">
              <p>{{ i.name }}</p>
              <em>{{ i.spec || '' }}{{ i.spec ? ' · ' : '' }}× {{ i.quantity }}</em>
            </div>
            <span class="item-price">¥{{ yuan(i.subtotalCents) }}</span>
          </div>
          <p v-if="o.items.length > 3" class="more-items">另有 {{ o.items.length - 3 }} 种商品</p>
        </div>

        <div class="order-foot">
          <span class="slot"><van-icon name="clock-o" /> {{ o.deliverySlot }}</span>
          <span class="amount">共 {{ o.itemCount }} 件 · <strong>¥{{ yuan(o.payableCents) }}</strong></span>
        </div>

        <div class="order-actions" @click.stop>
          <van-button
            v-if="o.status === 'PENDING_PAY'"
            size="small"
            round
            plain
            color="#9aa09a"
            @click="cancel(o)"
          >
            取消订单
          </van-button>
          <van-button
            v-if="o.status === 'PENDING_PAY'"
            size="small"
            round
            color="#557850"
            @click="pay(o)"
          >
            去支付
          </van-button>
          <van-button
            v-if="o.status === 'DELIVERING'"
            size="small"
            round
            color="#557850"
            @click="confirmReceive(o)"
          >
            确认收货
          </van-button>
          <van-button size="small" round plain color="#7a9b76" @click="goDetail(o.id)">查看详情</van-button>
        </div>
      </div>

      <div v-if="hasMore" class="more">
        <van-button size="small" round plain color="#7a9b76" :loading="loading" @click="loadMore">
          加载更多
        </van-button>
      </div>
    </div>

    <van-empty v-else-if="!loading" description="还没有这个状态的订单">
      <van-button round color="#7a9b76" class="empty-btn" @click="$router.replace('/shop')">去逛逛</van-button>
    </van-empty>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { get, put } from '../api/request'
import { statusClass, toneStyle, yuan } from '../utils/shop'

interface OrderItem {
  productId: number
  name: string
  spec?: string
  icon: string
  tone?: string
  quantity: number
  subtotalCents: number
}

interface Order {
  id: number
  orderNo: string
  status: string
  statusLabel: string
  deliverySlot: string
  payableCents: number
  itemCount: number
  items: OrderItem[]
}

interface PageVO<T> {
  records: T[]
  total: number
  hasMore: boolean
}

const router = useRouter()
const tabs = [
  { label: '全部', status: '' },
  { label: '待支付', status: 'PENDING_PAY' },
  { label: '备货中', status: 'PAID,PICKING' },
  { label: '配送中', status: 'DELIVERING' },
  { label: '已完成', status: 'COMPLETED' },
]
const active = ref(0)
const orders = ref<Order[]>([])
const page = ref(1)
const hasMore = ref(false)
const loading = ref(false)

async function load(append = false) {
  loading.value = true
  try {
    const data = await get<PageVO<Order>>('/shop/orders', {
      params: { status: tabs[active.value].status || undefined, page: page.value, size: 10 },
    })
    orders.value = append ? [...orders.value, ...data.records] : data.records
    hasMore.value = data.hasMore
  } finally {
    loading.value = false
  }
}

function onTabChange() {
  page.value = 1
  orders.value = []
  load()
}

function loadMore() {
  page.value += 1
  load(true)
}

function goDetail(id: number) {
  router.push(`/shop/orders/${id}`)
}

async function pay(order: Order) {
  await put(`/shop/orders/${order.id}/pay`)
  showSuccessToast('支付成功')
  await load()
}

async function cancel(order: Order) {
  await showConfirmDialog({
    title: '取消订单',
    message: '取消后商品会回到货架，库存同时归还。',
  })
  await put(`/shop/orders/${order.id}/cancel`)
  showSuccessToast('订单已取消')
  await load()
}

async function confirmReceive(order: Order) {
  await showConfirmDialog({ title: '确认收货', message: '确认已经收到商品了吗？' })
  await put(`/shop/orders/${order.id}/confirm`)
  showSuccessToast('已确认收货')
  await load()
}

onMounted(() => load())
</script>

<style scoped>
.orders-page {
  padding-bottom: 40px;
}

.list {
  padding-top: 12px;
}

.order {
  padding: 14px 16px;
}

.order-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
}

.no {
  font-size: 10px;
  color: #a8aea6;
  letter-spacing: 0.3px;
}

.status {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 9px;
  border-radius: 999px;
}

.status.amber {
  background: #fbf1e4;
  color: #9a6a28;
}

.status.blue {
  background: #eef2f6;
  color: #5c7f9a;
}

.status.mint {
  background: #eef4ec;
  color: #557850;
}

.status.plain {
  background: #f4f4f1;
  color: #8b918a;
}

.order-items {
  margin-top: 10px;
  border-top: 1px solid var(--yuji-line);
  padding-top: 6px;
}

.order-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 7px 0;
}

.thumb {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  flex-shrink: 0;
}

.item-main {
  flex: 1;
  min-width: 0;
}

.item-main p {
  margin: 0;
  font-size: 12px;
  line-height: 1.45;
  color: var(--yuji-ink);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.item-main em {
  font-style: normal;
  font-size: 10px;
  color: var(--yuji-muted);
}

.item-price {
  font-size: 11px;
  color: #8b918a;
}

.more-items {
  margin: 4px 0 0;
  font-size: 10px;
  color: var(--yuji-muted);
}

.order-foot {
  display: flex;
  flex-direction: column;
  gap: 4px;
  border-top: 1px solid var(--yuji-line);
  margin-top: 6px;
  padding-top: 10px;
  font-size: 10px;
  color: var(--yuji-muted);
}

.slot {
  display: flex;
  align-items: center;
  gap: 4px;
}

.amount {
  text-align: right;
  font-size: 12px;
}

.amount strong {
  font-size: 16px;
  color: #b0605f;
}

.order-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 10px;
}

.more {
  text-align: center;
  margin: 14px 0;
}

.empty-btn {
  width: 140px;
}
</style>
