<template>
  <div class="switcher" role="radiogroup" aria-label="切换已绑定老人">
    <button
      v-for="elder in elders"
      :key="elder.id"
      type="button"
      class="switcher__item"
      :class="{ 'is-active': elder.id === modelValue }"
      :aria-pressed="elder.id === modelValue"
      @click="$emit('update:modelValue', elder.id)"
    >
      <strong>{{ elder.name }}</strong>
      <small>{{ elder.relation || '家属' }} · {{ elder.community }}</small>
    </button>
    <p v-if="!elders.length" class="switcher__empty">还没有已生效的绑定，授权通过后才能查看健康摘要。</p>
  </div>
</template>

<script setup>
defineProps({
  elders: { type: Array, default: () => [] },
  modelValue: { type: String, default: '' }
})
defineEmits(['update:modelValue'])
</script>

<style lang="scss" scoped>
.switcher { display: flex; flex-wrap: wrap; gap: 8px; }
.switcher__item { min-height: 44px; padding: 8px 12px; border: 1px solid $border; border-radius: 8px; color: $text-1; background: $panel; cursor: pointer; text-align: left; }
.switcher__item.is-active { border-color: $primary; background: $primary-soft; }
.switcher__item strong, .switcher__item small { display: block; }
.switcher__item small { margin-top: 2px; color: $text-3; font-size: 12px; }
.switcher__empty { margin: 0; color: $text-2; font-size: 14px; }
</style>
