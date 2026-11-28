/** 她购前端公用格式化：金额、时间、商品卡片配色 */

export function yuan(cents?: number): string {
  return ((cents || 0) / 100).toFixed(2)
}

export function formatTime(value?: string | null): string {
  if (!value) return ''
  return value.replace('T', ' ').slice(0, 16)
}

const TONES: Record<string, string> = {
  mint: 'linear-gradient(150deg, #f2f8ef, #dfeedd)',
  pink: 'linear-gradient(150deg, #fbf0f2, #f3dde1)',
  amber: 'linear-gradient(150deg, #fdf5e8, #f6e6cc)',
  blue: 'linear-gradient(150deg, #eef4f8, #dce9f1)',
  sand: 'linear-gradient(150deg, #f8f4ec, #efe7d8)',
}

export function toneStyle(tone?: string) {
  return { background: TONES[tone || 'mint'] || TONES.mint }
}

const STATUS_TONE: Record<string, string> = {
  PENDING_PAY: 'amber',
  PAID: 'blue',
  PICKING: 'blue',
  DELIVERING: 'mint',
  COMPLETED: 'plain',
  CANCELLED: 'plain',
}

export function statusClass(status?: string): string {
  return STATUS_TONE[status || ''] || 'plain'
}

export function statusHint(status?: string): string {
  switch (status) {
    case 'PENDING_PAY':
      return '订单已创建，完成支付后我们就开始备货'
    case 'PAID':
      return '正在为你备货，拣货完成后交给配送'
    case 'PICKING':
      return '拣货中，马上安排骑手取货'
    case 'DELIVERING':
      return '骑手已取货，请留意电话'
    case 'COMPLETED':
      return '已送达，希望你用得舒服'
    case 'CANCELLED':
      return '订单已取消，库存已归还'
    default:
      return ''
  }
}
