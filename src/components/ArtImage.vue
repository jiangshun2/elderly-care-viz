<template>
  <picture class="art">
    <source :srcset="webp" type="image/webp" />
    <img
      :src="png"
      :alt="alt"
      :width="width"
      :height="height"
      :loading="eager ? 'eager' : 'lazy'"
      :fetchpriority="eager ? 'high' : undefined"
      decoding="async"
      :aria-hidden="alt ? undefined : 'true'"
      :style="{ height: size ? size + 'px' : 'auto', width: size ? 'auto' : '100%' }"
    />
  </picture>
</template>

<script setup>
/**
 * 插画图片：WebP 为主、PNG 回退（picture + source）。
 * 装饰性插画传空 alt 并自动 aria-hidden；承载信息的插画传具体 alt 文本。
 * width/height 固定，避免加载时的布局抖动；非首屏插画默认 lazy。
 */
defineProps({
  webp: { type: String, required: true },
  png: { type: String, required: true },
  alt: { type: String, default: '' },
  width: { type: Number, default: 420 },
  height: { type: Number, default: 420 },
  /** 展示高度（px）；不传则按宽度自适应 */
  size: { type: Number, default: 0 },
  /** 首屏大图设为 true：立即加载并提升优先级 */
  eager: { type: Boolean, default: false }
})
</script>

<style scoped>
.art {
  display: block;
  line-height: 0;
}

.art img {
  max-width: 100%;
  object-fit: contain;
}
</style>
