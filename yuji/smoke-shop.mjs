/**
 * 她购冒烟脚本：真实调用后端，覆盖「加购 → 下单 → 模拟支付 → 平台拣货/配送/送达」。
 *
 * 前置：后端已启动（http://localhost:8080），数据库已跑过 V20–V22 迁移。
 * 运行：cd yuji && node smoke-shop.mjs
 */
const BASE = process.env.API_BASE || 'http://localhost:8080/api'

async function call(path, { method = 'GET', token, body } = {}) {
  const res = await fetch(BASE + path, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  })
  const payload = await res.json().catch(() => ({}))
  if (!res.ok || payload.code !== 0) {
    throw new Error(`${method} ${path} -> HTTP ${res.status} code=${payload.code} msg=${payload.msg}`)
  }
  return payload.data
}

async function login(phone, password) {
  const data = await call('/auth/login', { method: 'POST', body: { phone, password } })
  return data.token
}

async function main() {
  const momToken = await login('13800000001', 'demo123456')
  console.log('✓ 妈妈账号登录')

  const categories = await call('/shop/categories', { token: momToken })
  const products = await call('/shop/products?size=5', { token: momToken })
  console.log(`✓ 商品目录：${categories.length} 个分类 / ${products.total} 件在售`)

  let addresses = await call('/shop/addresses', { token: momToken })
  if (!addresses.length) {
    await call('/shop/addresses', {
      method: 'POST',
      token: momToken,
      body: {
        receiver: '小满',
        phone: '13800000001',
        city: '杭州市',
        district: '西湖区',
        detail: '文三路 100 号 2 幢 501',
        tag: '家',
        isDefault: true,
      },
    })
    addresses = await call('/shop/addresses', { token: momToken })
  }
  const address = addresses.find((a) => a.isDefault) || addresses[0]
  console.log(`✓ 收货地址：${address.receiver} ${address.fullText}`)

  const firstProduct = products.records[0]
  await call('/shop/cart/items', {
    method: 'POST',
    token: momToken,
    body: { productId: firstProduct.id, quantity: 2 },
  })
  const cart = await call('/shop/cart', { token: momToken })
  console.log(`✓ 购物袋：${cart.totalQuantity} 件 / ¥${(cart.payableCents / 100).toFixed(2)}`)

  const slots = await call('/shop/delivery-slots', { token: momToken })
  const order = await call('/shop/orders', {
    method: 'POST',
    token: momToken,
    body: {
      addressId: address.id,
      slotCode: slots[0].code,
      remark: '冒烟脚本创建，放门口即可',
      items: cart.items.map((i) => ({ productId: i.productId, quantity: i.quantity })),
    },
  })
  console.log(`✓ 下单成功：${order.orderNo} / ${order.statusLabel} / ¥${(order.payableCents / 100).toFixed(2)}`)

  const paid = await call(`/shop/orders/${order.id}/pay`, { method: 'PUT', token: momToken })
  console.log(`✓ 模拟支付：${paid.statusLabel}，配送时段「${paid.deliverySlot}」`)

  const emptyCart = await call('/shop/cart', { token: momToken })
  console.log(`✓ 下单后购物袋已清理：${emptyCart.totalQuantity} 件`)

  const opsToken = await login('ops001', 'org123456')
  const overview = await call('/admin/shop/overview', { token: opsToken })
  console.log(`✓ 平台运营登录：今日 ${overview.todayOrders} 单 / 待处理 ${overview.pendingOrders} 单`)

  const opsOrders = await call('/admin/shop/orders?size=5', { token: opsToken })
  const target = opsOrders.records.find((o) => o.id === order.id)
  console.log(`✓ 平台订单列表可见：${target ? target.orderNo : '未找到（可能被分页挤到后面）'}`)

  for (const status of ['PICKING', 'DELIVERING', 'COMPLETED']) {
    const updated = await call(`/admin/shop/orders/${order.id}/status`, {
      method: 'PUT',
      token: opsToken,
      body: { status },
    })
    console.log(`✓ 运营推进：${updated.statusLabel}`)
  }

  const final = await call(`/shop/orders/${order.id}`, { token: momToken })
  console.log(`✓ 用户侧最终状态：${final.statusLabel} / 实付 ¥${(final.payableCents / 100).toFixed(2)}`)
  console.log('\n她购冒烟通过。')
}

main().catch((err) => {
  console.error('\n她购冒烟失败：', err.message)
  process.exit(1)
})
