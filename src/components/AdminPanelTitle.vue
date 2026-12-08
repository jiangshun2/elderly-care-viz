<template>
  <div class="admin-panel__head">
    <div>
      <span class="admin-kicker">{{ kicker }}</span>
      <h2>{{ title }}</h2>
    </div>
    <button v-if="action" type="button" @click="$emit('action')">{{ action }} ↗</button>
  </div>
</template>

<script setup>
defineProps({
  kicker: { type: String, default: '' },
  title: { type: String, default: '' },
  action: { type: String, default: '' }
})

defineEmits(['action'])
</script>
