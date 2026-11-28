<template>
  <div class="page profile-edit">
    <van-nav-bar title="编辑档案" left-arrow @click-left="$router.back()" />

    <div class="card">
      <p class="card-title">怎么称呼你</p>
      <van-field v-model="form.nickname" maxlength="20" placeholder="昵称即可，不用真名" />
    </div>

    <div class="card">
      <p class="card-title">当前阶段</p>
      <p class="muted">随时可以切换，首页建议会跟着变。</p>
      <div class="stages">
        <button
          v-for="s in stages"
          :key="s.key"
          class="stage-card"
          :class="{ active: form.stage === s.key }"
          @click="form.stage = s.key"
        >
          <strong>{{ s.title }}</strong>
          <em>{{ s.desc }}</em>
        </button>
      </div>
    </div>

    <!-- 按阶段补充信息 -->
    <div class="card">
      <template v-if="isPregnancy">
        <p class="card-title">孕期信息</p>
        <van-field v-model="form.lmpDate" label="末次月经" type="date" :max="today" placeholder="第一天" />
        <div class="or">或者</div>
        <van-field v-model="form.edd" label="预产期" type="date" placeholder="医生说的预产期" />
        <p class="muted" v-if="hasPregnancyProfile">
          修改孕周后，产检计划会按新孕周自动重排（已完成的产检不受影响）。
        </p>
      </template>

      <template v-else-if="form.stage === 'POSTPARTUM'">
        <p class="card-title">月子信息</p>
        <van-field v-model="form.deliveryDate" label="分娩日期" type="date" :max="today" placeholder="宝宝出生那天" />
        <van-field label="分娩方式">
          <template #input>
            <van-radio-group v-model="form.deliveryMode" direction="horizontal">
              <van-radio name="NATURAL">顺产</van-radio>
              <van-radio name="CESAREAN">剖宫产</van-radio>
            </van-radio-group>
          </template>
        </van-field>
      </template>

      <template v-else-if="form.stage === 'PARENTING'">
        <p class="card-title">宝宝信息</p>
        <van-field v-model="form.babyBirthDate" label="宝宝生日" type="date" :max="today" placeholder="选择日期" />
      </template>

      <template v-else>
        <p class="card-title">周期信息</p>
        <van-field v-model="form.lastPeriodDate" label="最近一次月经" type="date" :max="today" placeholder="第一天，可留空" />
        <van-field label="平均周期">
          <template #input>
            <van-stepper v-model="form.cycleLength" :min="21" :max="45" integer />
            <span class="unit">天</span>
          </template>
        </van-field>
        <van-field label="平均经期">
          <template #input>
            <van-stepper v-model="form.periodLength" :min="2" :max="10" integer />
            <span class="unit">天</span>
          </template>
        </van-field>
      </template>
    </div>

    <div class="card">
      <p class="card-title">最近最想解决什么？<span>选 1-3 个</span></p>
      <van-checkbox-group v-model="form.concerns" direction="horizontal" class="concerns">
        <van-checkbox v-for="c in concernOptions" :key="c" :name="c" shape="square">{{ c }}</van-checkbox>
      </van-checkbox-group>
    </div>

    <div class="save">
      <van-button round block type="primary" color="#7a9b76" :loading="saving" @click="save">
        保存修改
      </van-button>
    </div>
    <p class="disclaimer">健康数据仅用于生成你的建议，不会用于其他用途。</p>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showFailToast, showSuccessToast } from 'vant'
import { get, post, put } from '../api/request'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const today = new Date().toISOString().slice(0, 10)
const saving = ref(false)

const stages = [
  { key: 'CYCLE', title: '经期管理', desc: '周期记录、预测与经期饮食' },
  { key: 'PREPARE', title: '备孕', desc: '周期、叶酸与孕前准备' },
  { key: 'PREGNANT', title: '孕期', desc: '孕周、产检日历与报告' },
  { key: 'POSTPARTUM', title: '产后 / 月子', desc: '42 天调理、盆底与情绪' },
  { key: 'PARENTING', title: '育儿', desc: '按月龄的课程与照护' },
  { key: 'MENOPAUSE', title: '更年期', desc: '潮热、睡眠与情绪管理' },
]

const concernOptions = ['痛经', '经前不适', '睡眠', '情绪', '备孕', '产后恢复', '盆底', '育儿']

const form = reactive({
  nickname: auth.user?.nickname || '',
  stage: 'CYCLE',
  lastPeriodDate: '',
  lmpDate: '',
  edd: '',
  cycleLength: 28,
  periodLength: 5,
  deliveryDate: '',
  deliveryMode: 'NATURAL',
  babyBirthDate: '',
  concerns: [] as string[],
})

// 是否已有孕产档案（孕期日期改动走 PUT /profiles/mine）
const hasPregnancyProfile = ref(false)
const originalPregnancy = ref<{ lmpDate?: string; edd?: string } | null>(null)

const isPregnancy = computed(() => form.stage === 'PREPARE' || form.stage === 'PREGNANT')

onLoad()

async function onLoad() {
  const wellness = await get<{
    lifeStage: string
    lastPeriodDate?: string
    cycleLength: number
    periodLength: number
    babyBirthDate?: string
    deliveryDate?: string
    deliveryMode?: string
    concerns: string[]
  } | null>('/wellness/profiles/mine').catch(() => null)
  if (wellness) {
    form.stage = wellness.lifeStage || 'CYCLE'
    form.lastPeriodDate = wellness.lastPeriodDate || ''
    form.cycleLength = wellness.cycleLength || 28
    form.periodLength = wellness.periodLength || 5
    form.babyBirthDate = wellness.babyBirthDate || ''
    form.deliveryDate = wellness.deliveryDate || ''
    form.deliveryMode = wellness.deliveryMode || 'NATURAL'
    form.concerns = wellness.concerns || []
  }

  const pregnancy = await get<{
    nickname?: string
    lmpDate?: string
    edd?: string
    concerns?: string[]
  } | null>('/profiles/mine').catch(() => null)
  if (pregnancy) {
    hasPregnancyProfile.value = true
    originalPregnancy.value = { lmpDate: pregnancy.lmpDate, edd: pregnancy.edd }
    if (pregnancy.lmpDate) form.lmpDate = String(pregnancy.lmpDate).slice(0, 10)
    if (pregnancy.edd) form.edd = String(pregnancy.edd).slice(0, 10)
    if (pregnancy.concerns?.length && !form.concerns.length) form.concerns = pregnancy.concerns
    if (!form.stage || form.stage === 'CYCLE') form.stage = 'PREGNANT'
  }
}

async function save() {
  if (isPregnancy.value && !form.lmpDate && !form.edd) {
    return showFailToast('请填写末次月经或预产期')
  }
  if (form.stage === 'POSTPARTUM' && !form.deliveryDate) {
    return showFailToast('请选择分娩日期')
  }

  saving.value = true
  try {
    // 1. 孕产档案：已有就更新日期；没有则补建（首页切换到孕期后填日期的场景）
    if (isPregnancy.value && hasPregnancyProfile.value) {
      const changed =
        (form.lmpDate && form.lmpDate !== norm(originalPregnancy.value?.lmpDate)) ||
        (form.edd && form.edd !== norm(originalPregnancy.value?.edd))
      if (changed) {
        await put('/profiles/mine', {
          lmpDate: form.lmpDate || undefined,
          edd: form.edd || undefined,
          concerns: form.concerns,
        })
      }
    } else if (isPregnancy.value && !hasPregnancyProfile.value && (form.lmpDate || form.edd)) {
      await post('/profiles', {
        lmpDate: form.lmpDate || undefined,
        edd: form.edd || undefined,
        concerns: form.concerns,
      })
    }

    // 1.5 产后阶段填了分娩日期且还没有月子计划 → 自动生成
    if (form.stage === 'POSTPARTUM' && form.deliveryDate) {
      await post('/wellness/care/plans', {
        deliveryDate: form.deliveryDate,
        deliveryMode: form.deliveryMode,
      }).catch(() => null)
    }

    // 2. 全周期档案：阶段与建议参数（upsert，改阶段也走这里）
    await post('/wellness/profiles', {
      lifeStage: form.stage,
      nickname: form.nickname.trim() || undefined,
      lastPeriodDate: form.lastPeriodDate || undefined,
      cycleLength: form.cycleLength,
      periodLength: form.periodLength,
      babyBirthDate: form.babyBirthDate || undefined,
      deliveryDate: form.deliveryDate || undefined,
      deliveryMode: form.stage === 'POSTPARTUM' ? form.deliveryMode : undefined,
      concerns: form.concerns,
    })

    showSuccessToast('档案已更新')
    // 同步本地会话里的昵称，「我的」页立即生效
    if (form.nickname.trim() && auth.user) {
      auth.user = { ...auth.user, nickname: form.nickname.trim() }
      localStorage.setItem('user', JSON.stringify(auth.user))
    }
    router.back()
  } finally {
    saving.value = false
  }
}

function norm(date?: string) {
  return date ? String(date).slice(0, 10) : ''
}
</script>

<style scoped>
.card {
  margin: 12px 16px 0;
  padding: 18px 16px;
  background: #fff;
  border-radius: 18px;
  box-shadow: 0 8px 24px rgba(78, 96, 73, 0.05);
}

.card-title {
  margin: 0 0 6px;
  font-size: 14px;
  font-weight: 600;
  color: var(--yuji-ink);
}

.card-title span {
  font-size: 11px;
  font-weight: 400;
  color: var(--yuji-muted);
  margin-left: 6px;
}

.card .muted {
  margin: 0;
}

.stages {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
  margin-top: 10px;
}

.stage-card {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 12px;
  border-radius: 14px;
  border: 1px solid #eef0ea;
  background: #fff;
  text-align: left;
}

.stage-card.active {
  border-color: #9dbb98;
  background: #f7fbf5;
}

.stage-card strong {
  font-size: 13px;
  color: var(--yuji-ink);
}

.stage-card em {
  font-style: normal;
  font-size: 10px;
  line-height: 1.5;
  color: var(--yuji-muted);
}

.or {
  text-align: center;
  color: #bbb;
  margin: 8px 0;
  font-size: 12px;
}

.unit {
  margin-left: 8px;
  font-size: 12px;
  color: var(--yuji-muted);
}

.concerns {
  row-gap: 10px;
  margin-top: 8px;
}

.save {
  margin: 20px 16px 0;
}

.disclaimer {
  margin: 16px 24px 0;
  font-size: 11px;
  color: #b3b3b3;
  line-height: 1.7;
  text-align: center;
}
</style>
