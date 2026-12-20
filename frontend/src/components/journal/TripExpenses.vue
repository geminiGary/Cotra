<script setup>
import { computed, ref, watch } from 'vue'
import { useUserStore } from '@/store/user'
import { memberName, time, useAction, useQuery } from './useJournal'
import LoadState from './LoadState.vue'

const props = defineProps({ api: Object, members: Array, trip: Object })
const user = useUserStore()
const { busy, run } = useAction()
const draft = ref(null)
const confirm = ref(false)
const transferred = ref(false)
const historyId = ref(null)
const ledger = useQuery(async signal => {
  const [preview, expenses, history] = await Promise.all([
    props.api.preview(signal), props.api.expenses(signal), props.api.history(signal)
  ])
  return { preview, expenses, history }
})
const totals = useQuery(signal => props.api.expenseTotals(signal))
const summary = totals.data
function refreshLedger() {
  confirm.value = false
  transferred.value = false
  ledger.reload()
  totals.reload()
}
watch(() => props.members.map(m => m.userId).sort().join(','), refreshLedger)
const detail = useQuery(signal => historyId.value ? props.api.settlement(historyId.value, signal) : null)
const preview = computed(() => ledger.data.value?.preview)
const balance = computed(() => detail.data.value || preview.value)
const expenses = computed(() => detail.data.value?.expenses || ledger.data.value?.expenses)
const money = n => '¥' + Number(n).toFixed(2)
const name = id => {
  const m = props.members.find(m => m.userId === id)
  return m ? memberName(m) + ' (#' + id + ')' : '用户 #' + id
}
function create() {
  draft.value = {
    reason: '', amount: '', payerId: user.userId, location: '',
    expenseTime: props.trip.startTime.slice(0, 10) + 'T12:00',
    people: props.members.map(m => ({ userId: m.userId, selected: true, amount: '' })),
    equal: true
  }
}
// 金额转换成整数分后分摊，余数按成员顺序每人一分。
function cents(value) {
  const [whole, decimal = ''] = String(value).split('.')
  return Number(whole) * 100 + Number(decimal.padEnd(2, '0'))
}
const shares = computed(() => {
  const d = draft.value
  if (!d) return []
  const total = cents(d.amount)
  const people = d.people.filter(p => p.selected)
  return people.map((p, i) => ({
    userId: p.userId,
    cents: d.equal ? Math.floor(total / people.length) + Number(i < total % people.length) : cents(p.amount)
  }))
})
const valid = computed(() => draft.value?.reason.trim() && shares.value.length &&
  shares.value.every(s => s.cents > 0) && shares.value.reduce((sum, s) => sum + s.cents, 0) === cents(draft.value.amount))

async function save() {
  if (!valid.value) return
  const { reason, amount, location, expenseTime, payerId } = draft.value
  const data = {
    reason: reason.trim(), amount: Number(amount), location: location.trim() || null, expenseTime, payerId,
    shares: shares.value.map(s => ({ userId: s.userId, shareAmount: s.cents / 100 }))
  }
  if (await run(() => props.api.addExpense(data), '支出已记录')) {
    draft.value = null
    refreshLedger()
  }
}
async function remove(item) {
  if (await run(() => props.api.deleteExpense(item.expenseId), '支出已删除',
    '删除「' + item.reason + '」' + money(item.amount) + ' 的支出记录？')) refreshLedger()
}
async function settle() {
  if (!transferred.value || busy.value) return
  await run(() => props.api.settle(preview.value.unsettledExpenseIds), '已完成结算')
  refreshLedger()
}
</script>

<template>
  <div class="jr-row">
    <h2 v-if="historyId">历史结算 #{{ historyId }}</h2>
    <h2 v-else>
      全程支出
      <span v-if="summary" class="jr-totals-amount">¥{{ summary.totalAmount }}</span>
      <span v-else-if="totals.error.value && preview">{{ money(preview.totalAmount) }}</span>
    </h2>
    <div class="jr-actions">
      <button :disabled="busy || ledger.loading.value" @click="historyId = null; refreshLedger()">刷新账本</button>
      <button class="primary" :disabled="busy || !ledger.data.value || !members.length || !!historyId" @click="create">＋ 记一笔</button>
    </div>
  </div>
  <section v-if="!historyId" class="jr-expense-totals" aria-label="成员累计支出">
    <h3>成员累计支出</h3>
    <LoadState :query="totals">
      <small>分摊是每人承担的费用，垫付是每人先行支付的金额。两列均包含已结算和待结算的账单。</small>
      <table class="jr-totals-table" aria-label="全程累计分摊和垫付">
        <thead>
          <tr><th scope="col">成员</th><th scope="col">累计分摊</th><th scope="col">累计垫付</th></tr>
        </thead>
        <tbody>
          <tr v-for="m in summary.members" :key="m.userId">
            <th scope="row">
              <div class="jr-totals-name">
                <span>{{ m.nickname || '用户' }}</span>
                <span class="jr-totals-id">#{{ m.userId }}</span>
                <span v-if="m.userId === user.userId" class="jr-totals-me">我</span>
                <span v-if="m.activeMember" class="jr-totals-active">同行中</span>
                <span v-else class="jr-totals-left">已离队</span>
              </div>
            </th>
            <td class="jr-totals-share" data-label="累计分摊">¥{{ m.shareAmount }}</td>
            <td class="jr-totals-paid" data-label="累计垫付">¥{{ m.paidAmount }}</td>
          </tr>
        </tbody>
        <tfoot>
          <tr>
            <th scope="row">合计</th>
            <td class="jr-totals-share" data-label="累计分摊">¥{{ summary.totalAmount }}</td>
            <td class="jr-totals-paid" data-label="累计垫付">¥{{ summary.totalAmount }}</td>
          </tr>
        </tfoot>
      </table>
    </LoadState>
  </section>
  <LoadState :query="ledger">
    <div class="jr-actions jr-tools">
      <select v-model="historyId" aria-label="结算记录">
        <option :value="null">当前余额与全部支出</option>
        <option v-for="s in ledger.data.value.history" :key="s.settlementId" :value="s.settlementId">
          结算 #{{ s.settlementId }} · {{ time(s.settledAt) }} · {{ money(s.totalAmount) }}
        </option>
      </select>
      <template v-if="!historyId">
        <strong>待结算 {{ preview.unsettledExpenseCount }} 笔　{{ money(preview.unsettledAmount) }}</strong>
        <button :disabled="!preview.unsettledExpenseCount || busy" @click="transferred = false; confirm = true">结算预览</button>
      </template>
    </div>
    <LoadState :query="detail">
      <p v-if="historyId">结算人　{{ name(balance.settlement.operatorId) }}　结算金额 {{ money(balance.settlement.totalAmount) }}</p>
      <h3>{{ historyId ? '本次结算前的余额' : '当前待结算余额' }}</h3>
      <div class="jr-grid">
        <div v-for="b in balance.balances" :key="b.userId" class="jr-balance">
          {{ name(b.userId) }}
          <strong>{{ b.netAmount > 0 ? '应收 ' : b.netAmount < 0 ? '应付 ' : '已平账 ' }}{{ money(Math.abs(b.netAmount)) }}</strong>
          <small>垫付 {{ money(b.paidAmount) }} · 分摊 {{ money(b.shareAmount) }}</small>
        </div>
      </div>
      <h3>{{ historyId ? '本次结算的支出' : '全部支出明细' }}</h3>
      <p v-if="!expenses.length" class="jr-hint">还没有支出记录。</p>
      <article v-for="e in expenses" :key="e.expenseId" class="jr-item">
        <small>{{ time(e.expenseTime) }}　{{ e.location }}　{{ e.settlementId ? '已结算 #' + e.settlementId : '待结算' }}</small>
        <h3>{{ e.reason }}　{{ money(e.amount) }}</h3>
        <p>垫付人 {{ name(e.payerId) }}　记账人 {{ name(e.recorderId) }}</p>
        <details>
          <summary>分摊明细 · {{ e.shares.length }} 人</summary>
          <p v-for="s in e.shares" :key="s.userId">{{ name(s.userId) }}　{{ money(s.shareAmount) }}</p>
        </details>
        <button v-if="!historyId && !e.settlementId && e.recorderId === user.userId" class="danger" :disabled="busy" @click="remove(e)">删除支出</button>
      </article>
    </LoadState>
  </LoadState>
  <el-dialog :model-value="!!draft" title="记一笔" :before-close="() => { if (!busy) draft = null }" :close-on-click-modal="false">
    <form v-if="draft" class="jr-form" @submit.prevent="save">
      <label>支出事由<input v-model="draft.reason" maxlength="100" required /></label>
      <label>金额（元）<input v-model="draft.amount" type="number" min="0.01" max="99999999.99" step="0.01" required /></label>
      <label>垫付人<select v-model="draft.payerId"><option v-for="m in members" :key="m.userId" :value="m.userId">{{ name(m.userId) }}</option></select></label>
      <label>消费时间<input v-model="draft.expenseTime" type="datetime-local" required /></label>
      <label>地点（选填）<input v-model="draft.location" maxlength="100" /></label>
      <label>分摊方式<select v-model="draft.equal"><option :value="true">平均分摊</option><option :value="false">自定义金额</option></select></label>
      <div v-for="p in draft.people" :key="p.userId" class="jr-actions">
        <label><input v-model="p.selected" type="checkbox" /> {{ name(p.userId) }}</label>
        <input v-if="p.selected && !draft.equal" v-model="p.amount" type="number" min="0.01" step="0.01" required :aria-label="name(p.userId) + ' 分摊金额'" />
        <span v-else-if="p.selected">{{ money(shares.find(s => s.userId === p.userId).cents / 100) }}</span>
      </div>
      <small>每位分摊人至少 0.01 元，合计须等于支出金额。</small>
      <button class="primary" :disabled="busy || !valid">保存支出</button>
    </form>
  </el-dialog>
  <el-dialog v-model="confirm" title="结算预览" :close-on-click-modal="false" :before-close="done => { if (!busy) done() }">
    <div v-if="preview" class="jr-form">
      <strong>共 {{ preview.unsettledExpenseCount }} 笔 · {{ money(preview.unsettledAmount) }}</strong>
      <div v-for="b in preview.balances" :key="b.userId">{{ name(b.userId) }}　{{ b.netAmount > 0 ? '应收' : b.netAmount < 0 ? '应付' : '已平账' }} {{ money(Math.abs(b.netAmount)) }}</div>
      <p>结算只记录结果，不会发起转账。结算后无法删除这些支出。</p>
      <label><input v-model="transferred" type="checkbox" /> 已确认所有同伴完成线下转账</label>
      <button class="primary" :disabled="!transferred || busy" @click="settle">确认结算</button>
    </div>
  </el-dialog>
</template>
