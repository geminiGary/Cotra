<script setup>
import { computed, ref } from 'vue'
import { useUserStore } from '@/store/user'
import { memberName, time, useAction, useQuery, visitLabel } from './useJournal'
import LoadState from './LoadState.vue'

const props = defineProps({ api: Object, visits: Array, members: Array, initial: Number })
const user = useUserStore()
const scope = ref(props.initial)
const author = ref(null)
const draft = ref(null)
const { busy, run } = useAction()
const query = useQuery(signal => props.api.notes(signal, {
  ...(scope.value === 'trip' ? { tripOnly: true } : { visitId: scope.value }),
  authorId: author.value
}), [])
const notes = query.data
const authors = computed(() => {
  const names = new Map(props.members.map(m => [m.userId, memberName(m)]))
  for (const note of notes.value) names.set(note.authorId, note.authorNickname)
  if (author.value && !names.has(author.value)) names.set(author.value, '作者 #' + author.value)
  return names
})

function edit(note) {
  draft.value = note ? { id: note.noteId, title: note.title, content: note.content, visitId: note.visitId }
    : { title: '', content: '', visitId: typeof scope.value === 'number' ? scope.value : null }
}
async function save() {
  const { id, title, content, visitId } = draft.value
  if (await run(() => props.api.saveNote(id, { title: title.trim(), content, visitId }), '游记已保存')) {
    draft.value = null
    if (scope.value) scope.value = visitId || 'trip'
    author.value = null
    query.reload()
  }
}
async function remove(note) {
  if (await run(() => props.api.deleteNote(note.noteId), '游记已删除', '删除游记「' + note.title + '」？删除后无法恢复。')) query.reload()
}
</script>

<template>
  <div class="jr-row">
    <div class="jr-actions">
      <select v-model="scope" aria-label="游记归属">
        <option :value="null">全部游记</option>
        <option value="trip">仅整趟旅行</option>
        <option v-for="v in visits" :key="v.visitId" :value="v.visitId">{{ visitLabel(v) }}</option>
      </select>
      <select v-model="author" aria-label="游记作者">
        <option :value="null">全部作者</option>
        <option v-for="[id, name] in authors" :key="id" :value="id">{{ name }} · #{{ id }}</option>
      </select>
    </div>
    <button class="primary" @click="edit()">＋ 写游记</button>
  </div>
  <LoadState :query="query" empty="这里还没有游记。">
    <article v-for="note in notes" :key="note.noteId" class="jr-item">
      <small>{{ note.authorNickname }} · {{ time(note.createdAt) }}　{{ visitLabel(note.visitId ? note : null) }}</small>
      <h3>{{ note.title }}</h3>
      <p class="jr-text">{{ note.content }}</p>
      <div v-if="note.authorId === user.userId" class="jr-actions">
        <button @click="edit(note)">编辑游记</button>
        <button class="danger" :disabled="busy" @click="remove(note)">删除</button>
      </div>
    </article>
  </LoadState>
  <el-dialog :model-value="!!draft" :title="draft?.id ? '编辑游记' : '写游记'" :close-on-click-modal="false" :before-close="() => { if (!busy) draft = null }">
    <form v-if="draft" class="jr-form" @submit.prevent="save">
      <label>标题<input v-model="draft.title" maxlength="150" required /></label>
      <label>归属
        <select v-model="draft.visitId">
          <option :value="null">整趟旅行</option>
          <option v-for="v in visits" :key="v.visitId" :value="v.visitId">{{ visitLabel(v) }}</option>
        </select>
      </label>
      <label>正文<textarea v-model="draft.content" rows="8" required placeholder="写下旅途中的见闻…" /></label>
      <button class="primary" :disabled="busy || !draft.title.trim() || !draft.content.trim()">保存游记</button>
    </form>
  </el-dialog>
</template>
