<template>
  <div class="empty-art">
    <ArtImage :webp="webp" :png="png" alt="" :width="width" :height="height" :size="size" />
    <p v-if="description" class="empty-art__text">{{ description }}</p>
  </div>
</template>

<script setup>
import ArtImage from '@/components/ArtImage.vue'

/**
 * 空态插画：装饰性图形（alt 为空并 aria-hidden），说明文字承担语义，
 * 屏幕阅读器会读到文字而不是无意义的图形。
 */
defineProps({
  webp: { type: String, required: true },
  png: { type: String, required: true },
  description: { type: String, default: '' },
  width: { type: Number, default: 420 },
  height: { type: Number, default: 420 },
  size: { type: Number, default: 132 }
})
</script>

<style scoped>
.empty-art {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 18px 12px;
}

.empty-art__text {
  margin: 0;
  font-size: 12.5px;
  color: $text-3;
}
</style>
