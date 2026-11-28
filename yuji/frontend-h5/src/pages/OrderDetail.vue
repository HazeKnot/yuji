<template>
  <div class="page-secondary order-page">
    <van-nav-bar title="订单详情" left-arrow @click-left="$router.back()" />

    <template v-if="order">
      <div class="status-hero" :class="statusClass(order.status)">
        <div class="status-icon">
          <van-icon :name="statusIcon" size="26" />
        </div>
        <div>
          <p class="status-label">{{ order.statusLabel }}</p>
          <p class="status-hint">{{ statusHint(order.status) }}</p>
        </div>
      </div>

      <div class="card address">
        <div class="address-head">
          <van-icon name="location-o" size="18" color="#7a9b76" />
          <span class="receiver">{{ order.receiver }}</span>
          <span class="phone">{{ order.phone }}</span>
        </div>
        <p class="address-text">{{ order.addressText }}</p>
        <p class="slot"><van-icon name="clock-o" /> {{ order.deliverySlot }}</p>
      </div>

      <div class="card goods">
        <p class="card-title">{{ order.itemCount }} 件商品</p>
        <div v-for="i in order.items" :key="i.productId" class="goods-row">
          <div class="thumb" :style="toneStyle(i.tone)">{{ i.icon }}</div>
          <div class="goods-main">
            <p class="name">{{ i.name }}</p>
            <p class="spec">{{ i.spec || '' }} × {{ i.quantity }}</p>
          </div>
          <span class="price">¥{{ yuan(i.subtotalCents) }}</span>
        </div>
      </div>

      <div class="card summary">
        <div class="line"><span>商品金额</span><span>¥{{ yuan(order.itemsAmountCents) }}</span></div>
        <div class="line">
          <span>配送费</span>
          <span>{{ order.deliveryFeeCents ? '¥' + yuan(order.deliveryFeeCents) : '免配送费' }}</span>
        </div>
        <div class="line total">
          <span>实付</span><span class="total-price">¥{{ yuan(order.payableCents) }}</span>
        </div>
      </div>

      <div class="card info">
        <div class="line"><span>订单编号</span><span>{{ order.orderNo }}</span></div>
        <div class="line"><span>下单时间</span><span>{{ formatTime(order.createdAt) }}</span></div>
        <div v-if="order.paidAt" class="line"><span>支付时间</span><span>{{ formatTime(order.paidAt) }}</span></div>
        <div v-if="order.deliveredAt" class="line">
          <span>送达时间</span><span>{{ formatTime(order.deliveredAt) }}</span>
        </div>
        <div v-if="order.cancelledAt" class="line">
          <span>取消时间</span><span>{{ formatTime(order.cancelledAt) }}</span>
        </div>
        <div v-if="order.remark" class="line"><span>备注</span><span>{{ order.remark }}</span></div>
        <p class="mock">演示环境为模拟支付，不产生真实扣款与配送。</p>
      </div>

      <div class="bar">
        <template v-if="order.status === 'PENDING_PAY'">
          <van-button round plain color="#9aa09a" class="bar-btn" @click="cancel">取消订单</van-button>
          <van-button round color="#557850" class="bar-btn" @click="pay">去支付</van-button>
        </template>
        <template v-else-if="order.status === 'DELIVERING'">
          <van-button round color="#557850" class="bar-btn" @click="confirmReceive">确认收货</van-button>
        </template>
        <template v-else>
          <van-button round plain color="#7a9b76" class="bar-btn" @click="$router.push('/shop')">
            再去逛逛
          </van-button>
          <van-button round plain color="#7a9b76" class="bar-btn" @click="$router.push('/shop/orders')">
            全部订单
          </van-button>
        </template>
      </div>
    </template>

    <van-empty v-else-if="!loading" description="订单不存在" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import { get, put } from '../api/request'
import { formatTime, statusClass, statusHint, toneStyle, yuan } from '../utils/shop'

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
  receiver: string
  phone: string
  addressText: string
  deliverySlot: string
  remark?: string
  itemsAmountCents: number
  deliveryFeeCents: number
  payableCents: number
  itemCount: number
  createdAt: string
  paidAt?: string
  deliveredAt?: string
  cancelledAt?: string
  items: OrderItem[]
}

const route = useRoute()
const router = useRouter()
const order = ref<Order | null>(null)
const loading = ref(true)

const statusIcon = computed(() => {
  switch (order.value?.status) {
    case 'PENDING_PAY':
      return 'pending-payment'
    case 'PAID':
    case 'PICKING':
      return 'orders-o'
    case 'DELIVERING':
      return 'logistics'
    case 'COMPLETED':
      return 'passed'
    case 'CANCELLED':
      return 'close'
    default:
      return 'orders-o'
  }
})

async function load() {
  loading.value = true
  try {
    order.value = await get<Order>(`/shop/orders/${route.params.id}`)
  } catch {
    order.value = null
  } finally {
    loading.value = false
  }
}

async function pay() {
  if (!order.value) return
  order.value = await put<Order>(`/shop/orders/${order.value.id}/pay`)
  showSuccessToast('支付成功')
}

async function cancel() {
  if (!order.value) return
  await showConfirmDialog({ title: '取消订单', message: '取消后库存会归还，确定取消吗？' })
  order.value = await put<Order>(`/shop/orders/${order.value.id}/cancel`)
  showSuccessToast('订单已取消')
}

async function confirmReceive() {
  if (!order.value) return
  await showConfirmDialog({ title: '确认收货', message: '确认已经收到商品了吗？' })
  order.value = await put<Order>(`/shop/orders/${order.value.id}/confirm`)
  showSuccessToast('已确认收货')
}

onMounted(load)
</script>

<style scoped>
.order-page {
  padding-bottom: 92px;
}

.status-hero {
  margin: 10px 16px 0;
  padding: 20px;
  border-radius: 20px;
  display: flex;
  align-items: center;
  gap: 14px;
  background: #eef4ec;
}

.status-hero.amber {
  background: #fbf1e4;
}

.status-hero.blue {
  background: #eef2f6;
}

.status-hero.mint {
  background: #eef4ec;
}

.status-hero.plain {
  background: #f4f4f1;
}

.status-icon {
  width: 48px;
  height: 48px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.72);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #557850;
}

.status-label {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: var(--yuji-ink);
}

.status-hint {
  margin: 5px 0 0;
  font-size: 11px;
  line-height: 1.6;
  color: #7c8579;
}

.address-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.receiver {
  font-size: 14px;
  font-weight: 600;
}

.phone {
  font-size: 12px;
  color: var(--yuji-muted);
}

.address-text {
  margin: 8px 0 6px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--yuji-text);
}

.slot {
  margin: 0;
  font-size: 11px;
  color: #7a9b76;
  display: flex;
  align-items: center;
  gap: 4px;
}

.card-title {
  margin: 0 0 10px;
  font-size: 13px;
  font-weight: 600;
}

.goods-row {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 0;
  border-bottom: 1px solid var(--yuji-line);
}

.goods-row:last-child {
  border-bottom: none;
}

.thumb {
  width: 54px;
  height: 54px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  flex-shrink: 0;
}

.goods-main {
  flex: 1;
  min-width: 0;
}

.goods-main .name {
  margin: 0;
  font-size: 12px;
  line-height: 1.5;
}

.goods-main .spec {
  margin: 3px 0 0;
  font-size: 10px;
  color: var(--yuji-muted);
}

.price {
  font-size: 13px;
  font-weight: 600;
  color: #b0605f;
}

.summary,
.info {
  font-size: 11px;
  color: var(--yuji-text);
}

.line {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 5px 0;
  word-break: break-all;
}

.line.total {
  border-top: 1px solid var(--yuji-line);
  margin-top: 6px;
  padding-top: 12px;
  font-size: 14px;
  font-weight: 600;
}

.total-price {
  color: #b0605f;
  font-size: 18px;
}

.mock {
  margin: 10px 0 0;
  font-size: 10px;
  color: #b3b3b3;
}

.bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  gap: 10px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.97);
  border-top: 1px solid var(--yuji-line);
  z-index: 30;
}

.bar-btn {
  flex: 1;
}
</style>
