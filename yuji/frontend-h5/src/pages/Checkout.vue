<template>
  <div class="page-secondary checkout-page">
    <van-nav-bar title="确认订单" left-arrow @click-left="$router.back()" />

    <template v-if="items.length">
      <!-- 收货地址 -->
      <div class="card address" @click="openAddressPicker">
        <template v-if="selectedAddress">
          <div class="address-head">
            <span class="receiver">{{ selectedAddress.receiver }}</span>
            <span class="phone">{{ selectedAddress.phone }}</span>
            <span v-if="selectedAddress.tag" class="tag">{{ selectedAddress.tag }}</span>
            <van-icon name="arrow" color="#c4c4c4" class="arrow" />
          </div>
          <p class="address-text">
            {{ selectedAddress.fullText }}
            <span v-if="selectedAddress.isDefault" class="default">默认</span>
          </p>
        </template>
        <div v-else class="address-empty">
          <van-icon name="location-o" size="22" color="#7a9b76" />
          <div>
            <p>添加收货地址</p>
            <em>配送前会电话联系你</em>
          </div>
          <van-icon name="arrow" color="#c4c4c4" />
        </div>
      </div>

      <!-- 商品 -->
      <div class="card goods">
        <p class="card-title">商品 {{ itemCount }} 件</p>
        <div v-for="item in items" :key="item.productId" class="goods-row">
          <div class="thumb" :style="toneStyle(item.tone)">{{ item.icon }}</div>
          <div class="goods-main">
            <p class="name">{{ item.name }}</p>
            <p class="spec">{{ item.spec || '' }} × {{ item.quantity }}</p>
          </div>
          <span class="price">¥{{ yuan(item.priceCents * item.quantity) }}</span>
        </div>
      </div>

      <!-- 配送时段 -->
      <div class="card slots">
        <p class="card-title">配送时段</p>
        <div class="slot-list">
          <button
            v-for="slot in slots"
            :key="slot.code"
            class="slot"
            :class="{ active: selectedSlot === slot.code }"
            @click="selectedSlot = slot.code"
          >
            {{ slot.label }}
          </button>
        </div>
        <p class="slot-hint">演示环境不会真的配送，也不会产生费用。</p>
      </div>

      <!-- 备注 -->
      <div class="card">
        <van-field
          v-model="remark"
          label="备注"
          placeholder="如：放门口、到了打电话"
          maxlength="80"
          show-word-limit
        />
      </div>

      <!-- 金额 -->
      <div class="card summary">
        <div class="line">
          <span>商品金额</span><span>¥{{ yuan(itemsAmount) }}</span>
        </div>
        <div class="line">
          <span>配送费</span>
          <span>{{ deliveryFee ? '¥' + yuan(deliveryFee) : '免配送费' }}</span>
        </div>
        <p v-if="deliveryFee" class="gap">
          再买 ¥{{ yuan(4900 - itemsAmount) }} 免配送费
        </p>
        <div class="line total">
          <span>应付</span><span class="total-price">¥{{ yuan(payable) }}</span>
        </div>
        <p class="mock-tip">演示环境使用模拟支付，提交即视为支付成功。</p>
      </div>

      <div class="bar">
        <div class="bar-total">
          <span>应付</span>
          <strong>¥{{ yuan(payable) }}</strong>
        </div>
        <van-button round color="#557850" class="bar-btn" :loading="submitting" @click="submit">
          提交订单
        </van-button>
      </div>
    </template>

    <van-empty v-else description="没有要结算的商品">
      <van-button round color="#7a9b76" class="empty-btn" @click="$router.replace('/shop')">去逛逛</van-button>
    </van-empty>

    <van-popup v-model:show="showAddressPicker" position="bottom" round>
      <div class="picker">
        <p class="picker-title">选择收货地址</p>
        <div
          v-for="a in addresses"
          :key="a.id"
          class="picker-row"
          :class="{ active: a.id === selectedAddressId }"
          @click="chooseAddress(a.id)"
        >
          <div>
            <p class="picker-name">{{ a.receiver }} <span>{{ a.phone }}</span></p>
            <p class="picker-text">{{ a.fullText }}</p>
          </div>
          <van-icon v-if="a.id === selectedAddressId" name="success" color="#7a9b76" />
        </div>
        <p v-if="!addresses.length" class="picker-empty">还没有收货地址</p>
        <div class="picker-actions">
          <van-button plain round size="small" color="#7a9b76" @click="manageAddresses">管理地址</van-button>
          <van-button round size="small" color="#557850" @click="addAddress">新增地址</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { get, post, put } from '../api/request'
import { toneStyle, yuan } from '../utils/shop'

interface Address {
  id: number
  receiver: string
  phone: string
  fullText: string
  tag?: string
  isDefault: boolean
}

interface Slot {
  code: string
  label: string
}

interface CheckoutItem {
  productId: number
  name: string
  spec?: string
  priceCents: number
  icon: string
  tone?: string
  quantity: number
}

interface Cart {
  items: Array<CheckoutItem & { id: number }>
}

interface Order {
  id: number
}

const route = useRoute()
const router = useRouter()

const items = ref<CheckoutItem[]>([])
const addresses = ref<Address[]>([])
const selectedAddressId = ref<number | null>(null)
const slots = ref<Slot[]>([])
const selectedSlot = ref('')
const remark = ref('')
const submitting = ref(false)
const showAddressPicker = ref(false)

const selectedAddress = computed(() => addresses.value.find((a) => a.id === selectedAddressId.value) || null)
const itemsAmount = computed(() => items.value.reduce((sum, i) => sum + i.priceCents * i.quantity, 0))
const deliveryFee = computed(() => (itemsAmount.value >= 4900 || itemsAmount.value === 0 ? 0 : 500))
const payable = computed(() => itemsAmount.value + deliveryFee.value)
const itemCount = computed(() => items.value.reduce((sum, i) => sum + i.quantity, 0))

async function loadItems() {
  const sku = route.query.sku as string | undefined
  if (sku) {
    const product = await get<{
      id: number
      name: string
      spec?: string
      priceCents: number
      icon: string
      tone?: string
      stock: number
    }>(`/shop/products/${sku}`)
    const qty = Math.max(1, Math.min(99, Number(route.query.qty) || 1, product.stock || 1))
    items.value = [
      {
        productId: product.id,
        name: product.name,
        spec: product.spec,
        priceCents: product.priceCents,
        icon: product.icon,
        tone: product.tone,
        quantity: qty,
      },
    ]
    return
  }
  const cart = await get<Cart>('/shop/cart')
  items.value = cart.items.map((i) => ({
    productId: i.productId,
    name: i.name,
    spec: i.spec,
    priceCents: i.priceCents,
    icon: i.icon,
    tone: i.tone,
    quantity: i.quantity,
  }))
}

async function loadAddresses() {
  addresses.value = await get<Address[]>('/shop/addresses')
  const preferred = addresses.value.find((a) => a.isDefault) || addresses.value[0]
  if (preferred) selectedAddressId.value = preferred.id
}

async function loadSlots() {
  slots.value = await get<Slot[]>('/shop/delivery-slots').catch(() => [])
  if (!selectedSlot.value && slots.value.length) selectedSlot.value = slots.value[0].code
}

function openAddressPicker() {
  if (!addresses.value.length) {
    addAddress()
    return
  }
  showAddressPicker.value = true
}

function chooseAddress(id: number) {
  selectedAddressId.value = id
  showAddressPicker.value = false
}

function addAddress() {
  showAddressPicker.value = false
  router.push('/shop/addresses?add=1')
}

function manageAddresses() {
  showAddressPicker.value = false
  router.push('/shop/addresses')
}

async function submit() {
  if (submitting.value) return
  if (!selectedAddress.value) {
    showToast('请先选择收货地址')
    return
  }
  if (!selectedSlot.value) {
    showToast('请选择配送时段')
    return
  }
  submitting.value = true
  try {
    const order = await post<Order>('/shop/orders', {
      addressId: selectedAddress.value.id,
      slotCode: selectedSlot.value,
      remark: remark.value.trim() || undefined,
      items: items.value.map((i) => ({ productId: i.productId, quantity: i.quantity })),
    })
    try {
      await put(`/shop/orders/${order.id}/pay`)
      showToast('支付成功，正在备货')
    } catch {
      showToast('订单已创建，可在订单页继续支付')
    }
    router.replace(`/shop/orders/${order.id}`)
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await Promise.all([loadItems(), loadAddresses(), loadSlots()])
})
</script>

<style scoped>
.checkout-page {
  padding-bottom: 92px;
}

.card-title {
  margin: 0 0 12px;
  font-size: 13px;
  font-weight: 600;
  color: var(--yuji-ink);
}

.address-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding-right: 18px;
}

.receiver {
  font-size: 15px;
  font-weight: 600;
}

.phone {
  font-size: 12px;
  color: var(--yuji-muted);
}

.tag {
  font-size: 9px;
  padding: 2px 7px;
  border-radius: 999px;
  background: #eef4ec;
  color: #557850;
}

.arrow {
  margin-left: auto;
}

.address-text {
  margin: 8px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: var(--yuji-text);
}

.default {
  font-size: 9px;
  color: #7a9b76;
  margin-left: 6px;
}

.address-empty {
  display: flex;
  align-items: center;
  gap: 12px;
}

.address-empty div {
  flex: 1;
}

.address-empty p {
  margin: 0;
  font-size: 14px;
  font-weight: 500;
}

.address-empty em {
  font-style: normal;
  font-size: 10px;
  color: var(--yuji-muted);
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
  width: 52px;
  height: 52px;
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
  color: var(--yuji-ink);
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

.slots {
  padding-bottom: 14px;
}

.slot-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.slot {
  border: 1px solid #e6ece3;
  background: #fff;
  border-radius: 12px;
  padding: 8px 12px;
  font-size: 11px;
  color: #5f6b5c;
  text-align: left;
}

.slot.active {
  border-color: #8fb189;
  background: #eef4ec;
  color: #41603f;
  font-weight: 500;
}

.slot-hint {
  margin: 10px 0 0;
  font-size: 10px;
  color: #b3b3b3;
}

.summary {
  font-size: 12px;
}

.line {
  display: flex;
  justify-content: space-between;
  padding: 6px 0;
}

.gap {
  margin: 0 0 4px;
  font-size: 10px;
  color: #c58a55;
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

.mock-tip {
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
  align-items: center;
  gap: 14px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.97);
  border-top: 1px solid var(--yuji-line);
  z-index: 30;
}

.bar-total {
  display: flex;
  flex-direction: column;
  font-size: 10px;
  color: var(--yuji-muted);
}

.bar-total strong {
  font-size: 20px;
  color: #b0605f;
}

.bar-btn {
  flex: 1;
}

.empty-btn {
  width: 140px;
}

.picker {
  padding: 20px 20px calc(20px + env(safe-area-inset-bottom));
}

.picker-title {
  margin: 0 0 14px;
  font-size: 15px;
  font-weight: 600;
  text-align: center;
}

.picker-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 12px;
  border: 1px solid var(--yuji-line);
  border-radius: 14px;
  margin-bottom: 10px;
}

.picker-row.active {
  border-color: #bdd3b9;
  background: #f7fbf5;
}

.picker-name {
  margin: 0;
  font-size: 13px;
  font-weight: 500;
}

.picker-name span {
  font-weight: 400;
  font-size: 11px;
  color: var(--yuji-muted);
  margin-left: 6px;
}

.picker-text {
  margin: 4px 0 0;
  font-size: 11px;
  color: var(--yuji-muted);
  line-height: 1.6;
}

.picker-empty {
  text-align: center;
  font-size: 12px;
  color: var(--yuji-muted);
  padding: 20px 0;
}

.picker-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 14px;
}
</style>
