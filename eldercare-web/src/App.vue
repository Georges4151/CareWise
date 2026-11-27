<template>
  <router-view />
</template>

<script setup>
import { onMounted, watch } from 'vue'
import { useAppStore } from '@/store/app'

const appStore = useAppStore()

watch(
  () => appStore.fontLarge,
  (val) => appStore.applyFontClass(val),
  { immediate: true }
)

onMounted(() => appStore.applyFontClass())
</script>
