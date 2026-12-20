<script setup>
import { regions } from '@/api/journal'
import { useQuery } from './useJournal'
import LoadState from './LoadState.vue'

defineProps({ required: Boolean })
const province = defineModel('province')
const city = defineModel('city')
const roots = useQuery(signal => regions(undefined, signal), [])
const children = useQuery(signal => province.value ? regions(province.value, signal) : [], [])
</script>

<template>
  <LoadState :query="roots" empty="暂无地区，请检查地区数据是否已初始化">
    <label>省级地区
      <select v-model="province" :required="required" @change="city = null">
        <option :value="null">{{ required ? '请选择地区' : '全部地区' }}</option>
        <option v-for="r in roots.data.value" :key="r.regionId" :value="r.regionId">{{ r.name }}</option>
      </select>
    </label>
    <LoadState :query="children">
      <label v-if="children.data.value.length">城市
        <select v-model="city">
          <option :value="null">{{ required ? '仅记录省级地区' : '全部城市' }}</option>
          <option v-for="r in children.data.value" :key="r.regionId" :value="r.regionId">{{ r.name }}</option>
        </select>
      </label>
    </LoadState>
  </LoadState>
</template>
