// src/mock/index.js —— 演示用，接真后端后把 main.js 里的 import './mock' 删掉
import service from '@/utils/request'

if (import.meta.env.VITE_USE_MOCK !== 'false') {
  const ok = (data) => ({ code: 200, message: 'ok', data })
  const parse = (cfg) => { try { return cfg.data ? JSON.parse(cfg.data) : {} } catch { return {} } }

  const regions = [
    { id: 1, name: '浙江省', children: [
      { id: 11, name: '杭州市', children: [] },
      { id: 12, name: '宁波市', children: [] }
    ]},
    { id: 2, name: '四川省', children: [{ id: 21, name: '成都市', children: [] }] }
  ]

  const trips = [
    { id: 1, title: '杭州三日', visitTime: '2025-04-05 09:00:00', regionId: 11, regionName: '杭州市',
      remark: '西湖骑行，断桥人太多了', companions: [{ id: 2, nickname: '小祺' }] },
    { id: 2, title: '成都吃火锅', visitTime: '2025-07-12 18:30:00', regionId: 21, regionName: '成都市',
      remark: '宽窄巷子', companions: [{ id: 3, nickname: '锦鹏' }] }
  ]
  let seq = 3

  const routes = [
    ['POST', /^\/user\/login$/, () => ok({ token: 'mock-token', user: { id: 1, username: 'demo', nickname: '小朴' } })],
    ['POST', /^\/user\/register$/, () => ok(null)],
    ['GET', /^\/user\/profile$/, () => ok({ id: 1, username: 'demo', nickname: '小朴' })],
    ['PUT', /^\/user\/profile$/, () => ok(null)],
    ['GET', /^\/regions\/tree$/, () => ok(regions)],
    ['GET', /^\/trips$/, (cfg) => {
      const kw = cfg.params?.keyword || ''
      const rows = trips.filter(t => !kw || t.title.includes(kw))
      return ok({ records: rows, total: rows.length })
    }],
    ['GET', /^\/trips\/(\d+)$/, (cfg) => {
      const id = Number(cfg.url.split('/').pop())
      return ok(trips.find(t => t.id === id) || {})
    }],
    ['POST', /^\/trips$/, (cfg) => {
      const b = parse(cfg)
      const region = regions.flatMap(r => [r, ...(r.children || [])]).find(x => x.id === b.regionId)
      trips.unshift({ id: seq++, companions: [], regionName: region?.name || '—', ...b })
      return ok(null)
    }],
    ['PUT', /^\/trips\/(\d+)$/, (cfg) => {
      const id = Number(cfg.url.split('/').pop())
      const b = parse(cfg)
      const t = trips.find(x => x.id === id)
      if (t) Object.assign(t, b)
      return ok(null)
    }],
    ['DELETE', /^\/trips\/(\d+)$/, (cfg) => {
      const id = Number(cfg.url.split('/').pop())
      const i = trips.findIndex(x => x.id === id)
      if (i > -1) trips.splice(i, 1)
      return ok(null)
    }],
    ['GET', /^\/trips\/(\d+)\/journals$/, () => ok([])],
    ['GET', /^\/trips\/(\d+)\/photos$/, () => ok([])],
    ['GET', /^\/trips\/(\d+)\/expenses$/, () => ok([])]
  ]

  service.defaults.adapter = async (config) => {
    await new Promise(r => setTimeout(r, 250))
    const url = config.url || ''
    const method = (config.method || 'get').toUpperCase()
    const hit = routes.find(([m, re]) => m === method && re.test(url))
    const data = hit ? hit[2](config) : { code: 404, message: `mock 未实现 ${method} ${url}` }
    return { data, status: 200, statusText: 'OK', headers: {}, config }
  }
  console.info('[CoTra] mock 已启用，账号 demo / 任意密码')
}
