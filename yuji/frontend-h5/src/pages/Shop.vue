<template>
  <div class="page shop-page">
    <van-nav-bar title="她购 · 生活馆">
      <template #right>
        <van-badge :content="cart.totalQuantity || ''" :show-zero="false">
          <van-icon name="shopping-cart-o" size="22" color="#41603f" @click="$router.push('/shop/cart')" />
        </van-badge>
      </template>
    </van-nav-bar>

    <div class="hero">
      <div class="hero-row">
        <div>
          <p class="hero-eyebrow">她购 DELIVERY</p>
          <p class="hero-title">今天需要的<br />现在就在路上</p>
          <p class="hero-sub">经期 / 孕期 / 产后 / 居家，只挑她真正会用</p>
        </div>
        <span class="hero-emoji">🛵</span>
      </div>
      <div class="hero-pills">
        <span>30 分钟送达</span>
        <span>满 ¥49 免配送费</span>
        <span>模拟支付</span>
      </div>
    </div>

    <van-search
      v-model="keyword"
      placeholder="搜卫生巾、托腹带、纸尿裤…"
      shape="round"
      background="transparent"
      @search="reload"
      @clear="reload"
    />

    <div class="cats">
      <button class="cat" :class="{ active: !categoryId }" @click="pickCategory(null)">全部</button>
      <button
        v-for="c in categories"
        :key="c.id"
        class="cat"
        :class="{ active: categoryId === c.id }"
        @click="pickCategory(c.id)"
      >
        <span>{{ c.icon }}</span>{{ c.name }}
      </button>
    </div>

    <div class="sort-row">
      <span class="result-hint">{{ total }} 件商品</span>
      <div class="sorts">
        <button :class="{ active: sort === 'recommend' }" @click="setSort('recommend')">推荐</button>
        <button :class="{ active: sort === 'sales' }" @click="setSort('sales')">销量</button>
        <button :class="{ active: sort === 'price_asc' }" @click="setSort('price_asc')">价格 ↑</button>
        <button :class="{ active: sort === 'price_desc' }" @click="setSort('price_desc')">价格 ↓</button>
      </div>
    </div>

    <div v-if="products.length" class="grid">
      <div v-for="p in products" :key="p.id" class="product" @click="$router.push(`/shop/product/${p.id}`)">
        <div class="thumb" :style="toneStyle(p.tone)">
          <span class="emoji">{{ p.icon }}</span>
          <em v-if="p.originalPriceCents && p.originalPriceCents > p.priceCents" class="save">
            省 ¥{{ yuan(p.originalPriceCents - p.priceCents) }}
          </em>
        </div>
        <p class="name">{{ p.name }}</p>
        <p class="sub">{{ p.spec || p.subtitle }}</p>
        <div class="price-row">
          <span class="price"><i>¥</i>{{ yuan(p.priceCents) }}</span>
          <button class="add" @click.stop="addToCart(p)">
            <van-icon name="plus" size="14" />
          </button>
        </div>
        <p v-if="p.stock < 10" class="stock">仅剩 {{ p.stock }} 件</p>
      </div>
    </div>

    <van-empty v-if="!loading && !products.length" description="暂无匹配商品，换个关键词试试" />

    <div v-if="hasMore" class="more">
      <van-button size="small" round plain color="#7a9b76" :loading="loading" @click="loadMore">
        加载更多
      </van-button>
    </div>

    <p class="disclaimer">她购只售卖日用品，不提供药品与医疗建议。模拟支付仅用于演示。</p>

    <div v-if="cart.totalQuantity" class="cart-bar">
      <div class="cart-left">
        <span class="cart-icon"><van-icon name="shopping-cart" size="20" /></span>
        <div>
          <p class="cart-count">{{ cart.totalQuantity }} 件</p>
          <p class="cart-total">¥{{ yuan(cart.itemsAmountCents) }}</p>
        </div>
      </div>
      <button class="cart-go" @click="$router.push('/shop/cart')">去购物袋</button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { showSuccessToast } from 'vant'
import { get, post } from '../api/request'
import { toneStyle, yuan } from '../utils/shop'

interface Category {
  id: number
  name: string
  icon: string
}

interface Product {
  id: number
  name: string
  subtitle?: string
  spec?: string
  priceCents: number
  originalPriceCents?: number
  stock: number
  icon: string
  tone?: string
}

interface PageVO<T> {
  records: T[]
  total: number
  page: number
  hasMore: boolean
}

interface Cart {
  totalQuantity: number
  itemsAmountCents: number
}

const categories = ref<Category[]>([])
const products = ref<Product[]>([])
const keyword = ref('')
const categoryId = ref<number | null>(null)
const sort = ref('recommend')
const page = ref(1)
const total = ref(0)
const hasMore = ref(false)
const loading = ref(false)
const cart = reactive<Cart>({ totalQuantity: 0, itemsAmountCents: 0 })

async function loadProducts(append = false) {
  loading.value = true
  try {
    const data = await get<PageVO<Product>>('/shop/products', {
      params: {
        keyword: keyword.value.trim() || undefined,
        categoryId: categoryId.value || undefined,
        sort: sort.value,
        page: page.value,
        size: 20,
      },
    })
    products.value = append ? [...products.value, ...data.records] : data.records
    total.value = data.total
    hasMore.value = data.hasMore
  } finally {
    loading.value = false
  }
}

async function reload() {
  page.value = 1
  await loadProducts()
}

function loadMore() {
  page.value += 1
  loadProducts(true)
}

function pickCategory(id: number | null) {
  categoryId.value = id
  reload()
}

function setSort(value: string) {
  sort.value = value
  reload()
}

async function loadCart() {
  const data = await get<Cart>('/shop/cart').catch(() => null)
  if (data) {
    cart.totalQuantity = data.totalQuantity
    cart.itemsAmountCents = data.itemsAmountCents
  }
}

async function addToCart(p: Product) {
  const data = await post<Cart>('/shop/cart/items', { productId: p.id, quantity: 1 })
  cart.totalQuantity = data.totalQuantity
  cart.itemsAmountCents = data.itemsAmountCents
  showSuccessToast('已加入购物袋')
}

onMounted(async () => {
  categories.value = await get<Category[]>('/shop/categories').catch(() => [])
  await Promise.all([reload(), loadCart()])
})
</script>

<style scoped>
.shop-page {
  padding-bottom: 150px;
}

.hero {
  margin: 10px 16px 4px;
  padding: 22px 20px 16px;
  border-radius: 24px;
  background: linear-gradient(145deg, #6f936c 0%, #557850 60%, #41603f 100%);
  color: #fff;
  position: relative;
  overflow: hidden;
}

.hero::after {
  content: '';
  position: absolute;
  width: 170px;
  height: 170px;
  right: -50px;
  top: -70px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
}

.hero-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  position: relative;
  z-index: 1;
}

.hero-eyebrow {
  margin: 0;
  font-size: 10px;
  letter-spacing: 2px;
  opacity: 0.7;
}

.hero-title {
  margin: 8px 0 6px;
  font-size: 23px;
  line-height: 1.35;
  font-weight: 600;
}

.hero-sub {
  margin: 0;
  font-size: 11px;
  opacity: 0.82;
  line-height: 1.6;
}

.hero-emoji {
  font-size: 46px;
  line-height: 1;
  filter: drop-shadow(0 6px 10px rgba(0, 0, 0, 0.15));
}

.hero-pills {
  display: flex;
  gap: 8px;
  margin-top: 16px;
  position: relative;
  z-index: 1;
  flex-wrap: wrap;
}

.hero-pills span {
  font-size: 10px;
  padding: 4px 9px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.16);
}

.cats {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding: 4px 16px 8px;
  scrollbar-width: none;
}

.cats::-webkit-scrollbar {
  display: none;
}

.cat {
  flex-shrink: 0;
  border: 1px solid #e6ece3;
  background: #fff;
  color: #5f6b5c;
  border-radius: 999px;
  padding: 7px 13px;
  font-size: 12px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.cat.active {
  background: #eef4ec;
  border-color: #bdd3b9;
  color: #41603f;
  font-weight: 500;
}

.sort-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: 6px 20px 10px;
}

.result-hint {
  font-size: 11px;
  color: var(--yuji-muted);
}

.sorts {
  display: flex;
  gap: 12px;
}

.sorts button {
  border: none;
  background: transparent;
  font-size: 11px;
  color: #9aa09a;
  padding: 2px 0;
}

.sorts button.active {
  color: var(--yuji-primary-deep);
  font-weight: 600;
}

.grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
  padding: 0 16px;
}

.product {
  background: #fff;
  border-radius: 18px;
  padding: 10px;
  box-shadow: 0 8px 20px rgba(78, 96, 73, 0.05);
  display: flex;
  flex-direction: column;
}

.thumb {
  position: relative;
  border-radius: 14px;
  height: 112px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.thumb .emoji {
  font-size: 46px;
  filter: drop-shadow(0 6px 8px rgba(78, 96, 73, 0.12));
}

.save {
  position: absolute;
  left: 8px;
  top: 8px;
  font-style: normal;
  font-size: 9px;
  padding: 2px 7px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.86);
  color: #a25f68;
}

.name {
  margin: 10px 0 3px;
  font-size: 13px;
  font-weight: 500;
  line-height: 1.45;
  color: var(--yuji-ink);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 38px;
}

.sub {
  margin: 0;
  font-size: 10px;
  color: var(--yuji-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.price-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}

.price {
  font-size: 17px;
  font-weight: 700;
  color: #b0605f;
}

.price i {
  font-style: normal;
  font-size: 11px;
  margin-right: 1px;
}

.add {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  border: none;
  background: var(--yuji-primary-dark);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
}

.stock {
  margin: 4px 0 0;
  font-size: 9px;
  color: #c58a55;
}

.more {
  text-align: center;
  margin: 18px 0 0;
}

.disclaimer {
  margin: 24px 24px 0;
  font-size: 10px;
  line-height: 1.7;
  color: #b3b3b3;
  text-align: center;
}

.cart-bar {
  position: fixed;
  left: 16px;
  right: 16px;
  bottom: 62px;
  background: #2f3a2e;
  border-radius: 999px;
  padding: 9px 10px 9px 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 12px 24px rgba(47, 58, 46, 0.28);
  z-index: 20;
}

.cart-left {
  display: flex;
  align-items: center;
  gap: 10px;
  color: #fff;
}

.cart-icon {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.14);
  display: flex;
  align-items: center;
  justify-content: center;
}

.cart-count {
  margin: 0;
  font-size: 10px;
  opacity: 0.75;
}

.cart-total {
  margin: 2px 0 0;
  font-size: 14px;
  font-weight: 600;
}

.cart-go {
  border: none;
  border-radius: 999px;
  padding: 9px 18px;
  background: #a8c3a4;
  color: #2f3a2e;
  font-size: 13px;
  font-weight: 600;
}
</style>
