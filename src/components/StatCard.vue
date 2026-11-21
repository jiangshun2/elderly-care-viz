<template>
  <div class="stat" :class="[`stat--${tone}`]">
    <div class="stat__icon" v-if="icon || $slots.icon">
      <slot name="icon">
        <AppIcon :name="icon" :size="20" />
      </slot>
    </div>
    <div class="stat__main">
      <div class="stat__label">
        <span class="stat__text">{{ label }}</span>
        <el-tooltip v-if="tipText" :content="tipText" placement="top" :show-after="120" effect="light">
          <span class="stat__tip">?</span>
        </el-tooltip>
      </div>
      <div class="stat__value u-num">
        {{ value }}<span class="stat__unit" v-if="unit">{{ unit }}</span>
      </div>
      <div class="stat__foot" v-if="$slots.foot">
        <slot name="foot"></slot>
      </div>
    </div>
  </div>
</template>

<script setup>
import AppIcon from '@/components/AppIcon.vue'

defineProps({
  label: { type: String, required: true },
  value: { type: [String, Number], required: true },
  unit: { type: String, default: '' },
  icon: { type: String, default: '' },
  tone: { type: String, default: 'primary' },
  tipText: { type: String, default: '' }
})
</script>

<style lang="scss" scoped>
.stat {
  position: relative;
  display: flex;
  align-items: center;
  gap: 13px;
  padding: 15px 16px;
  background: $panel;
  border: 1px solid $border;
  border-radius: $radius;
  box-shadow: $shadow-sm;
  overflow: hidden;
  transition: transform .18s ease, box-shadow .18s ease;

  &::after {
    content: '';
    position: absolute;
    right: -28px;
    top: -28px;
    width: 86px;
    height: 86px;
    border-radius: 50%;
    background: currentColor;
    opacity: .06;
  }

  &:hover {
    transform: translateY(-2px);
    box-shadow: $shadow-md;
  }
}

.stat__icon {
  width: 42px;
  height: 42px;
  border-radius: 11px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  /* 图标底色用加深一档的色值，保证白色图标与底色对比度不低于 3:1 */
  background: var(--tile, currentColor);
  color: $primary;

  svg {
    color: #fff;
    stroke-width: 1.8;
  }
}

.stat__main {
  min-width: 0;
  flex: 1;
}

.stat__label {
  font-size: 12px;
  color: $text-3;
  display: flex;
  align-items: center;
  gap: 5px;
}

.stat__text {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.stat__tip {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 13px;
  height: 13px;
  border-radius: 50%;
  background: $border-soft;
  color: $text-3;
  font-size: 9px;
  line-height: 1;
  font-weight: 600;
  cursor: help;
  transition: background .18s ease, color .18s ease;

  &:hover {
    background: $primary;
    color: #fff;
  }
}

.stat__value {
  font-size: 25px;
  font-weight: 700;
  color: $text-1;
  line-height: 1.25;
  margin-top: 3px;
}

.stat__unit {
  font-size: 12px;
  font-weight: 500;
  color: $text-3;
  margin-left: 3px;
}

.stat__foot {
  margin-top: 3px;
  font-size: 11px;
  color: $text-3;
}

// —— 色调 —— color 用于强调与装饰，--tile 用于图标底色（已按对比度加深）
.stat--primary { color: $primary; --tile: #3a6ff0; }
.stat--teal    { color: $teal;    --tile: #0d8b82; }
.stat--amber   { color: $amber;   --tile: #c2740f; }
.stat--red     { color: $red;     --tile: #d1402f; }
.stat--green   { color: $green;   --tile: #1d8b55; }
.stat--purple  { color: $purple;  --tile: #6749d6; }
.stat--cyan    { color: $cyan;    --tile: #1588ad; }
</style>
