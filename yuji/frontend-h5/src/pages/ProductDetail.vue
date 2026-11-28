<template>
  <div class="page-secondary detail-page">
    <van-nav-bar title="商品详情" left-arrow @click-left="$router.back()">
      <template #right>
        <van-badge :content="cartCount || ''" :show-zero="false">
          <van-icon name="shopping-cart-o" size="21" color="#41603f" @click="$router.push('/shop/cart')" />
        </van-badge>
      </template>
    </van-nav-bar>

    <template v-if="product">
      <div class="visual" :style="toneStyle(product.tone)">
        <span class="emoji">{{ product.icon }}</span>
        <span v-if="product.brand" class="brand">{{ product.brand }}</span>
      </div>

      <div class="card info">
        <div class="price-line">
          <span class="price"><i>¥</i>{{ yuan(product.priceCents) }}</span>
          <span v-if="product.originalPriceCents" class="origin">¥{{ yuan(product.originalPriceCents) }}</span>
          <span class="unit" v-if="product.unit">/ {{ product.unit }}</span>
        </div>
        <h2 class="name">{{ product.name }}</h2>
        <p class="subtitle">{{ product.subtitle }}</p>
        <div class="tags">
          <span v-for="t in product.tags" :key="t" class="pill">{{ t }}</span>
        </div>
        <div class="meta">
          <span>{{ product.spec || '标准装' }}</span>
          <span>已售 {{ product.soldCount }}</span>
          <span :class="{ low: product.stock < 10 }">库存 {{ product.stock }}</span>
        </div>
        <div class="qty-row">
          <span>购买数量</span>
          <van-stepper v-model="quantity" :min="1" :max="Math.max(1, Math.min(99, product.stock))" integer />
        </div>
      </div>

      <div class="card promise">
        <div class="promise-item">
          <span class="dot" />
          <div>
            <strong>30 分钟送到家</strong>
            <em>演示环境不产生真实配送</em>
          </div>
        </div>
        <div class="promise-item">
          <span class="dot" />
          <div>
            <strong>满 ¥49 免配送费</strong>
            <em>未满收取 ¥5 配送费</em>
          </div>
        </div>
        <div class="promise-item">
          <span class="dot" />
          <div>
            <strong>日用品，不做医疗宣称</strong>
            <em>身体不适请先咨询医生</em>
          </div>
        </div>
      </div>

      <div class="section-title"><h3>商品说明</h3></div>
      <div class="card desc">
        <p>{{ product.description || '这件商品还没有补充更多说明。' }}</p>
        <p class="muted">分类：{{ product.categoryName }}　规格：{{ product.spec || '—' }}</p>
      </div>
    </template>

    <van-empty v-else-if="!loading" description="商品不存在或已下架" />

    <div class="action-bar">
      <button class="icon-btn" @click="$router.push('/shop/orders')">
        <van-icon name="orders-o" size="20" />
        <span>订单</span>
      </button>
      <button class="icon-btn" @click="$router.push('/shop/cart')">
        <van-badge :content="cartCount || ''" :show-zero="false">
          <van-icon name="shopping-cart-o" size="20" />
        </van-badge>
        <span>购物袋</span>
      </button>
      <van-button
        round
        plain
        color="#7a9b76"
        class="btn-cart"
        :disabled="!product || product.stock <= 0"
        @click="addToCart"
      >
        加入购物袋
      </van-button>
      <van-button round color="#557850" class="btn-buy" :disabled="!product || product.stock <= 0" @click="buyNow">
        立即购买
      </van-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast } from 'vant'
import { get, post } from '../api/request'
import { toneStyle, yuan } from '../utils/shop'

interface Product {
  id: number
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
  tone?: string
  tags: string[]
  description?: string
  categoryName?: string
}

const route = useRoute()
const router = useRouter()
const product = ref<Product | null>(null)
const quantity = ref(1)
const cartCount = ref(0)
const loading = ref(true)

async function load() {
  loading.value = true
  try {
    product.value = await get<Product>(`/shop/products/${route.params.id}`)
  } catch {
    product.value = null
  } finally {
    loading.value = false
  }
}

async function refreshCart() {
  const data = await get<{ totalQuantity: number }>('/shop/cart').catch(() => null)
  cartCount.value = data?.totalQuantity || 0
}

async function addToCart() {
  if (!product.value) return
  const data = await post<{ totalQuantity: number }>('/shop/cart/items', {
    productId: product.value.id,
    quantity: quantity.value,
  })
  cartCount.value = data.totalQuantity
  showSuccessToast('已加入购物袋')
}

function buyNow() {
  if (!product.value) return
  router.push({ path: '/shop/checkout', query: { sku: String(product.value.id), qty: String(quantity.value) } })
}

onMounted(async () => {
  await Promise.all([load(), refreshCart()])
})
</script>

<style scoped>
.detail-page {
  padding-bottom: 96px;
}

.visual {
  margin: 8px 16px 0;
  height: 210px;
  border-radius: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
}

.visual .emoji {
  font-size: 92px;
  filter: drop-shadow(0 12px 16px rgba(78, 96, 73, 0.16));
}

.visual .brand {
  position: absolute;
  left: 18px;
  bottom: 16px;
  font-size: 10px;
  letter-spacing: 1px;
  color: #7c8a78;
  background: rgba(255, 255, 255, 0.7);
  padding: 4px 9px;
  border-radius: 999px;
}

.info {
  margin-top: 12px;
}

.price-line {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.price {
  font-size: 28px;
  font-weight: 700;
  color: #b0605f;
  line-height: 1;
}

.price i {
  font-style: normal;
  font-size: 14px;
  margin-right: 2px;
}

.origin {
  font-size: 12px;
  color: #b9bcb6;
  text-decoration: line-through;
}

.unit {
  font-size: 11px;
  color: var(--yuji-muted);
}

.name {
  margin: 12px 0 6px;
  font-size: 19px;
  line-height: 1.4;
  color: var(--yuji-ink);
}

.subtitle {
  margin: 0;
  font-size: 12px;
  color: var(--yuji-muted);
}

.tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 12px;
}

.meta {
  display: flex;
  gap: 18px;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid var(--yuji-line);
  font-size: 11px;
  color: var(--yuji-muted);
}

.meta .low {
  color: #c58a55;
}

.qty-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 14px;
  font-size: 13px;
  color: var(--yuji-text);
}

.promise {
  padding: 6px 16px;
}

.promise-item {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px solid var(--yuji-line);
}

.promise-item:last-child {
  border-bottom: none;
}

.promise-item .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #a8c3a4;
  margin-top: 6px;
  flex-shrink: 0;
}

.promise-item strong {
  display: block;
  font-size: 12px;
  font-weight: 500;
  color: var(--yuji-ink);
}

.promise-item em {
  font-style: normal;
  font-size: 10px;
  color: var(--yuji-muted);
}

.desc p {
  margin: 0 0 10px;
  font-size: 13px;
  line-height: 1.85;
  color: var(--yuji-text);
}

.desc p.muted {
  margin-bottom: 0;
  font-size: 11px;
}

.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(12px);
  border-top: 1px solid var(--yuji-line);
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px calc(10px + env(safe-area-inset-bottom));
  z-index: 30;
}

.icon-btn {
  border: none;
  background: transparent;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  font-size: 9px;
  color: #7c8579;
  min-width: 42px;
}

.btn-cart {
  flex: 1;
  height: 40px;
}

.btn-buy {
  flex: 1;
  height: 40px;
}
</style>
