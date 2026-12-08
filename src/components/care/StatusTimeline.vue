<template>
  <ol class="timeline">
    <li v-for="(item, index) in items" :key="`${item.at}-${index}`">
      <span class="timeline__dot" aria-hidden="true"></span>
      <div>
        <strong>{{ item.title }}</strong>
        <small>{{ item.at }} · {{ item.actor }}</small>
        <p>{{ item.detail }}</p>
      </div>
    </li>
    <li v-if="!items.length" class="timeline__empty">还没有处理记录</li>
  </ol>
</template>

<script setup>
defineProps({
  items: { type: Array, default: () => [] }
})
</script>

<style lang="scss" scoped>
.timeline { display: grid; gap: 0; margin: 8px 0 0; padding: 0; list-style: none; }
.timeline li { display: grid; grid-template-columns: 16px minmax(0, 1fr); gap: 10px; }
.timeline__dot { position: relative; width: 10px; height: 10px; margin-top: 4px; border-radius: 50%; background: $primary; }
.timeline li:not(:last-child) .timeline__dot::after { content: ''; position: absolute; top: 12px; left: 4px; width: 2px; height: calc(100% + 8px); background: $border; }
.timeline strong, .timeline small, .timeline p { display: block; }
.timeline strong { font-size: 13px; }
.timeline small { margin-top: 2px; color: $text-3; font-size: 12px; }
.timeline p { margin: 2px 0 12px; color: $text-2; font-size: 13px; }
.timeline__empty { color: $text-3; font-size: 13px; }
</style>
