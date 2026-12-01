<template>
  <el-dialog
    v-model="visible"
    title="编辑标题"
    width="min(420px, calc(100vw - 32px))"
    :close-on-click-modal="false"
    :close-on-press-escape="!saving"
    :show-close="!saving"
    @closed="emit('close')"
  >
    <el-form label-position="top" :disabled="saving" @submit.prevent="save">
      <el-form-item label="原始标题" required>
        <el-input v-model="title" maxlength="255" />
      </el-form-item>
      <el-form-item label="中文标题">
        <el-input v-model="chineseTitle" maxlength="255" clearable />
      </el-form-item>
      <div class="actions">
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" native-type="submit" :disabled="!canSave" :loading="saving">保存</el-button>
      </div>
    </el-form>
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useStore } from 'vuex'
import server from '@/util/request'

const props = defineProps({ manga: { type: Object, required: true } })
const emit = defineEmits(['saved', 'close'])
const store = useStore()
const visible = ref(true)
const saving = ref(false)
const title = ref(props.manga.title)
const chineseTitle = ref(props.manga.chineseTitle ?? '')
const canSave = computed(() => Boolean(title.value.trim()) && (
  title.value.trim() !== props.manga.title || chineseTitle.value.trim() !== (props.manga.chineseTitle ?? '')
))

async function save() {
  if (!canSave.value || saving.value) return

  const titles = { title: title.value.trim(), chineseTitle: chineseTitle.value.trim() }
  saving.value = true
  try {
    await server.put(`/manga/${props.manga.id}`, titles)
    store.commit('markMangaTitlesChanged')
    emit('saved', titles)
    visible.value = false
    ElMessage.success('标题已更新')
  } catch (error) {
    console.error('更新漫画标题失败', error)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.actions {
  display: flex;
  justify-content: flex-end;
}
</style>
