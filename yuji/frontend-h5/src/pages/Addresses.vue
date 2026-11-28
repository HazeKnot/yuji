<template>
  <div class="page-secondary addr-page">
    <van-nav-bar title="收货地址" left-arrow @click-left="$router.back()">
      <template #right>
        <span class="add-link" @click="openCreate">新增</span>
      </template>
    </van-nav-bar>

    <div v-if="addresses.length" class="list">
      <div v-for="a in addresses" :key="a.id" class="card addr">
        <div class="head">
          <strong>{{ a.receiver }}</strong>
          <span class="phone">{{ a.phone }}</span>
          <span v-if="a.tag" class="tag">{{ a.tag }}</span>
          <span v-if="a.isDefault" class="default">默认</span>
        </div>
        <p class="text">{{ a.fullText }}</p>
        <div class="actions">
          <button v-if="!a.isDefault" @click="setDefault(a)">设为默认</button>
          <button @click="openEdit(a)">编辑</button>
          <button class="danger" @click="remove(a)">删除</button>
        </div>
      </div>
    </div>

    <van-empty v-else-if="!loading" description="还没有收货地址">
      <van-button round color="#7a9b76" class="empty-btn" @click="openCreate">添加地址</van-button>
    </van-empty>

    <div class="foot-tip">最多保存 10 个地址。配送前骑手会电话联系你。</div>

    <van-popup v-model:show="showForm" position="bottom" round :close-on-click-overlay="false">
      <div class="form">
        <p class="form-title">{{ form.id ? '编辑地址' : '新增地址' }}</p>

        <div class="field">
          <label>收货人</label>
          <input v-model.trim="form.receiver" maxlength="20" placeholder="怎么称呼你" />
        </div>
        <div class="field">
          <label>手机号</label>
          <input v-model.trim="form.phone" maxlength="11" inputmode="numeric" placeholder="11 位手机号" />
        </div>
        <div class="field-row">
          <div class="field">
            <label>城市</label>
            <input v-model.trim="form.city" maxlength="20" placeholder="如 杭州市" />
          </div>
          <div class="field">
            <label>区县</label>
            <input v-model.trim="form.district" maxlength="20" placeholder="如 西湖区" />
          </div>
        </div>
        <div class="field">
          <label>详细地址</label>
          <input v-model.trim="form.detail" maxlength="100" placeholder="小区、楼栋、门牌号" />
        </div>

        <div class="field">
          <label>标签</label>
          <div class="tags">
            <button
              v-for="t in ['家', '公司', '其他']"
              :key="t"
              :class="{ active: form.tag === t }"
              @click="form.tag = form.tag === t ? '' : t"
            >
              {{ t }}
            </button>
          </div>
        </div>

        <div class="switch-row">
          <span>设为默认地址</span>
          <van-switch v-model="form.isDefault" size="20" active-color="#7a9b76" />
        </div>

        <van-button block round color="#557850" :loading="saving" class="save" @click="save">保存</van-button>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showToast } from 'vant'
import { del, get, post, put } from '../api/request'

interface Address {
  id: number
  receiver: string
  phone: string
  city: string
  district?: string
  detail: string
  tag?: string
  isDefault: boolean
  fullText: string
}

const route = useRoute()
const router = useRouter()
const addresses = ref<Address[]>([])
const loading = ref(true)
const showForm = ref(false)
const saving = ref(false)

const form = reactive({
  id: undefined as number | undefined,
  receiver: '',
  phone: '',
  city: '',
  district: '',
  detail: '',
  tag: '',
  isDefault: false,
})

function resetForm() {
  Object.assign(form, {
    id: undefined,
    receiver: '',
    phone: '',
    city: '',
    district: '',
    detail: '',
    tag: '家',
    isDefault: false,
  })
}

async function load() {
  loading.value = true
  try {
    addresses.value = await get<Address[]>('/shop/addresses')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  resetForm()
  form.isDefault = addresses.value.length === 0
  showForm.value = true
}

function openEdit(a: Address) {
  Object.assign(form, {
    id: a.id,
    receiver: a.receiver,
    phone: a.phone,
    city: a.city,
    district: a.district || '',
    detail: a.detail,
    tag: a.tag || '',
    isDefault: a.isDefault,
  })
  showForm.value = true
}

async function save() {
  if (!form.receiver) return showToast('请填写收货人')
  if (!/^1\d{10}$/.test(form.phone)) return showToast('请填写 11 位手机号')
  if (!form.city) return showToast('请填写城市')
  if (!form.detail) return showToast('请填写详细地址')

  saving.value = true
  try {
    const payload = {
      receiver: form.receiver,
      phone: form.phone,
      city: form.city,
      district: form.district || undefined,
      detail: form.detail,
      tag: form.tag || undefined,
      isDefault: form.isDefault,
    }
    if (form.id) {
      await put(`/shop/addresses/${form.id}`, payload)
    } else {
      await post('/shop/addresses', payload)
    }
    showSuccessToast('已保存')
    showForm.value = false
    await load()
    if (route.query.add) {
      router.back()
    }
  } finally {
    saving.value = false
  }
}

async function setDefault(a: Address) {
  addresses.value = await put<Address[]>(`/shop/addresses/${a.id}/default`)
  showSuccessToast('已设为默认')
}

async function remove(a: Address) {
  await showConfirmDialog({ title: '删除地址', message: `确定删除「${a.receiver}」这个收货地址吗？` })
  await del(`/shop/addresses/${a.id}`)
  showSuccessToast('已删除')
  await load()
}

onMounted(async () => {
  await load()
  if (route.query.add) {
    openCreate()
  }
})
</script>

<style scoped>
.addr-page {
  padding-bottom: 30px;
}

.add-link {
  font-size: 13px;
  color: #557850;
}

.list {
  padding-top: 4px;
}

.head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.head strong {
  font-size: 14px;
}

.phone {
  font-size: 12px;
  color: var(--yuji-muted);
}

.tag,
.default {
  font-size: 9px;
  padding: 2px 7px;
  border-radius: 999px;
}

.tag {
  background: #f4f4f1;
  color: #8b918a;
}

.default {
  background: #eef4ec;
  color: #557850;
}

.text {
  margin: 8px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: var(--yuji-text);
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 16px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--yuji-line);
}

.actions button {
  border: none;
  background: transparent;
  font-size: 11px;
  color: #7a8577;
  padding: 0;
}

.actions button.danger {
  color: #b0605f;
}

.empty-btn {
  width: 140px;
}

.foot-tip {
  margin: 18px 24px;
  font-size: 10px;
  line-height: 1.7;
  color: #b3b3b3;
  text-align: center;
}

.form {
  padding: 22px 20px calc(22px + env(safe-area-inset-bottom));
}

.form-title {
  margin: 0 0 18px;
  text-align: center;
  font-size: 15px;
  font-weight: 600;
}

.field {
  margin-bottom: 14px;
  flex: 1;
}

.field label {
  display: block;
  font-size: 11px;
  color: var(--yuji-muted);
  margin-bottom: 6px;
}

.field input {
  width: 100%;
  border: 1px solid #e6e9e2;
  background: #fbfbf9;
  border-radius: 12px;
  padding: 10px 12px;
  font-size: 13px;
  color: var(--yuji-ink);
  outline: none;
}

.field input:focus {
  border-color: #bdd3b9;
  background: #fff;
}

.field-row {
  display: flex;
  gap: 10px;
}

.tags {
  display: flex;
  gap: 8px;
}

.tags button {
  border: 1px solid #e6e9e2;
  background: #fff;
  border-radius: 999px;
  padding: 6px 16px;
  font-size: 12px;
  color: #6f786c;
}

.tags button.active {
  border-color: #8fb189;
  background: #eef4ec;
  color: #41603f;
}

.switch-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 6px 0 20px;
  font-size: 13px;
}

.save {
  height: 44px;
}
</style>
