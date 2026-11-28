<template>
  <div class="page-secondary cart-page">
    <van-nav-bar title="购物袋" left-arrow @click-left="$router.back()">
      <template #right>
        <span v-if="cart.items.length" class="clear" @click="clearAll">清空</span>
      </template>
    </van-nav-bar>

    <template v-if="cart.items.length">
      <div class="delivery-tip">
        <van-icon name="clock-o" size="16" />
        <span>大约 30 分钟送达，满 ¥{{ yuan(cart.freeDeliveryThresholdCents) }} 免配送费</span>
      </div>

      <div class="card list">
        <van-swipe-cell v-for="item in cart.items" :key="item.id">
          <div class="row">
            <div class="thumb" :style="toneStyle(item.tone)">{{ item.icon }}</div>
            <div class="row-main">
              <p class="name">{{ item.name }}</p>
              <p class="spec">{{ item.spec || '' }}{{ item.unit ? ' · ' + item.unit : '' }}</p>
              <div class="row-foot">
                <span class="price">¥{{ yuan(item.priceCents) }}</span>
                <van-stepper
                  :model-value="item.quantity"
                  :min="1"
                  :max="Math.max(1, Math.min(99, item.stock))"
                  integer
                  button-size="24"
                  @change="(value: number | string) => changeQty(item, Number(value))"
                />
              </div>
              <p v-if="item.stock < item.quantity" class="warn">库存不足，请调整数量</p>
            </div>
          </div>
          <template #right>
            <van-button square type="danger" class="del" text="删除" @click="remove(item)" />
          </template>
        </van-swipe-cell>
      </div>

      <div class="card summary">
        <div class="line">
          <span>商品金额</span>
          <span>¥{{ yuan(cart.itemsAmountCents) }}</span>
        </div>
        <div class="line">
          <span>配送费</span>
          <span>{{ cart.deliveryFeeCents ? '¥' + yuan(cart.deliveryFeeCents) : '免配送费' }}</span>
        </div>
        <p v-if="gapToFree > 0" class="gap">再买 ¥{{ yuan(gapToFree) }} 就能免配送费</p>
        <div class="line total">
          <span>合计</span>
          <span class="total-price">¥{{ yuan(cart.payableCents) }}</span>
        </div>
      </div>

      <div class="bar">
        <div class="bar-total">
          <span>合计</span>
          <strong>¥{{ yuan(cart.payableCents) }}</strong>
        </div>
        <van-button round color="#557850" class="bar-btn" @click="$router.push('/shop/checkout')">
          去结算（{{ cart.totalQuantity }}）
        </van-button>
      </div>
    </template>

    <van-empty v-else description="购物袋还是空的">
      <van-button round color="#7a9b76" class="empty-btn" @click="$router.replace('/shop')">去逛逛</van-button>
    </van-empty>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { showSuccessToast } from 'vant'
import { get, put, del } from '../api/request'
import { toneStyle, yuan } from '../utils/shop'

interface CartItem {
  id: number
  productId: number
  name: string
  spec?: string
  unit?: string
  priceCents: number
  icon: string
  tone?: string
  quantity: number
  subtotalCents: number
  stock: number
}

interface Cart {
  items: CartItem[]
  totalQuantity: number
  itemsAmountCents: number
  deliveryFeeCents: number
  payableCents: number
  freeDeliveryThresholdCents: number
}

const cart = ref<Cart>({
  items: [],
  totalQuantity: 0,
  itemsAmountCents: 0,
  deliveryFeeCents: 0,
  payableCents: 0,
  freeDeliveryThresholdCents: 4900,
})

const gapToFree = computed(() =>
  cart.value.itemsAmountCents > 0
    ? Math.max(0, cart.value.freeDeliveryThresholdCents - cart.value.itemsAmountCents)
    : 0,
)

async function load() {
  cart.value = await get<Cart>('/shop/cart')
}

async function changeQty(item: CartItem, quantity: number) {
  cart.value = await put<Cart>(`/shop/cart/items/${item.id}`, { quantity })
}

async function remove(item: CartItem) {
  cart.value = await del<Cart>(`/shop/cart/items/${item.id}`)
  showSuccessToast('已移出购物袋')
}

async function clearAll() {
  cart.value = await del<Cart>('/shop/cart')
  showSuccessToast('购物袋已清空')
}

onMounted(load)
</script>

<style scoped>
.cart-page {
  padding-bottom: 96px;
}

.clear {
  font-size: 12px;
  color: #9aa09a;
}

.delivery-tip {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 8px 20px 0;
  padding: 9px 12px;
  border-radius: 12px;
  background: #eef4ec;
  color: #557850;
  font-size: 11px;
}

.list {
  padding: 4px 16px;
}

.row {
  display: flex;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px solid var(--yuji-line);
  background: #fff;
}

.row:last-child {
  border-bottom: none;
}

.thumb {
  width: 74px;
  height: 74px;
  border-radius: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32px;
  flex-shrink: 0;
}

.row-main {
  flex: 1;
  min-width: 0;
}

.name {
  margin: 0;
  font-size: 13px;
  font-weight: 500;
  line-height: 1.5;
  color: var(--yuji-ink);
}

.spec {
  margin: 4px 0 0;
  font-size: 10px;
  color: var(--yuji-muted);
}

.row-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}

.price {
  font-size: 16px;
  font-weight: 700;
  color: #b0605f;
}

.warn {
  margin: 4px 0 0;
  font-size: 10px;
  color: #c58a55;
}

.del {
  height: 100%;
}

.summary {
  font-size: 12px;
  color: var(--yuji-text);
}

.line {
  display: flex;
  justify-content: space-between;
  padding: 6px 0;
}

.gap {
  margin: 2px 0 6px;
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

.bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  background: rgba(255, 255, 255, 0.97);
  border-top: 1px solid var(--yuji-line);
  z-index: 30;
}

.bar-total {
  display: flex;
  flex-direction: column;
  gap: 1px;
  font-size: 10px;
  color: var(--yuji-muted);
}

.bar-total strong {
  font-size: 20px;
  color: #b0605f;
}

.bar-btn {
  flex: 1;
  max-width: 200px;
}

.empty-btn {
  width: 140px;
}
</style>
