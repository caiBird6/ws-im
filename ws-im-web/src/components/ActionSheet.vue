<script setup>
/**
 * 长按 / 右键弹出的操作面板。
 * 液态玻璃：半透明深色 + 模糊 + 内侧高光，浮在消息之上。
 */
const props = defineProps({
  visible: { type: Boolean, default: false },
  title: { type: String, default: '' },
  /** [{ key, label, danger }] */
  actions: { type: Array, default: () => [] },
  /** 面板停靠位置：居中的小面板（桌面），还是贴底（移动端） */
  x: { type: Number, default: 0 },
  y: { type: Number, default: 0 }
})
const emit = defineEmits(['update:visible', 'pick'])

function close() {
  emit('update:visible', false)
}

function pick(a) {
  emit('update:visible', false)
  emit('pick', a.key)
}
</script>

<template>
  <transition name="sheet">
    <div v-if="visible" class="mask" @click="close" @contextmenu.prevent>
      <div class="panel" @click.stop>
        <div v-if="title" class="title">{{ title }}</div>
        <button
          v-for="a in actions"
          :key="a.key"
          class="item"
          :class="{ danger: a.danger, muted: a.hint }"
          @click="pick(a)"
        >
          {{ a.label }}
          <span v-if="a.hint" class="hint">{{ a.hint }}</span>
        </button>

        <button class="item cancel" @click="close">取消</button>
      </div>
    </div>
  </transition>
</template>

<style scoped>
.mask {
  position: fixed;
  inset: 0;
  z-index: 60;
  background: rgba(15, 20, 28, 0.32);
  display: flex;
  flex-direction: column;
  justify-content: flex-end;
  align-items: center;
  padding-bottom: 28px;
}

.panel {
  width: 280px;
  border-radius: 16px;
  overflow: hidden;
  animation: rise 0.2s cubic-bezier(0.22, 1, 0.36, 1);

  background: var(--surface);
  border: 1px solid rgba(0, 0, 0, 0.11);
  box-shadow:
    0 30px 60px -18px rgba(17, 24, 39, 0.12),
    inset 0 1px 0 rgba(0, 0, 0, 0.06);
}

@keyframes rise {
  from {
    transform: translateY(10px) scale(0.97);
    opacity: 0;
  }
  to {
    transform: translateY(0) scale(1);
    opacity: 1;
  }
}

.title {
  padding: 13px 16px;
  font-size: 12px;
  color: var(--text-3);
  text-align: center;
  border-bottom: 1px solid rgba(0, 0, 0, 0.04);
  line-height: 1.5;
  word-break: break-all;
}

.item {
  display: block;
  width: 100%;
  height: 46px;
  border: 0;
  border-bottom: 1px solid rgba(0, 0, 0, 0.04);
  background: transparent;
  font-size: 14px;
  color: var(--text);
  cursor: pointer;
  transition: background 0.14s;
  -webkit-tap-highlight-color: transparent;
}

.item:last-child {
  border-bottom: 0;
}

.item:hover {
  background: rgba(0, 0, 0, 0.04);
}

.item:active {
  background: rgba(0, 0, 0, 0.055);
}

.item.danger {
  color: var(--danger);
}

/* 有 hint 的项（比如超时撤不回）整体压暗一档 */
.item.muted {
  color: var(--text-3);
}

.hint {
  margin-left: 7px;
  font-size: 11px;
  color: var(--text-2);
}

.item.cancel {
  color: var(--text-3);
  font-size: 13px;
}

.sheet-enter-active,
.sheet-leave-active {
  transition: opacity 0.18s;
}
.sheet-enter-from,
.sheet-leave-to {
  opacity: 0;
}
</style>
