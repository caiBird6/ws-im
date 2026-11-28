<script setup>
import { computed } from 'vue'

/**
 * 头像：有 src 就显示图片，没有就用昵称首字 + 稳定渐变生成。
 * 同一名字永远同一个配色（哈希取模），刷新不会变。
 */
const props = defineProps({
  name: { type: String, default: '' },
  src: { type: String, default: '' },
  size: { type: Number, default: 44 },
  online: { type: Boolean, default: false },
  showOnline: { type: Boolean, default: false },
  /** 圆角大小比例：0.28 偏方，0.5 正圆 */
  radius: { type: Number, default: 0.3 }
})

const GRADIENTS = [
  ['#8794e8', '#4f5cc4'],
  ['#54c8bf', '#1f9a90'],
  ['#e0b264', '#bc8828'],
  ['#a68ce0', '#7458c4'],
  ['#68b3dd', '#2f7fb8'],
  ['#e090b4', '#b85b8c'],
  ['#e09a68', '#bd6d2f'],
  ['#9dc85c', '#6d9c2a'],
  ['#7fc4e8', '#3d84bc']
]

const colorPair = computed(() => {
  const s = String(props.name || '?')
  let h = 0
  for (let i = 0; i < s.length; i++) h = (h * 131 + s.charCodeAt(i)) % 100000
  return GRADIENTS[h % GRADIENTS.length]
})

const initial = computed(() => String(props.name || '?').slice(0, 1))

const style = computed(() => {
  const s = props.size
  return {
    width: s + 'px',
    height: s + 'px',
    background: props.src
      ? 'rgba(255, 255, 255, 0.08)'
      : `linear-gradient(145deg, ${colorPair.value[0]}, ${colorPair.value[1]})`,
    fontSize: Math.round(s * 0.4) + 'px',
    borderRadius: Math.round(s * props.radius) + 'px'
  }
})
</script>

<template>
  <div class="avatar" :style="style">
    <img v-if="src" :src="src" alt="" class="photo" />
    <template v-else>{{ initial }}</template>
    <i v-if="showOnline" class="online" :class="{ on: online }"></i>
  </div>
</template>

<style scoped>
.avatar {
  position: relative;
  color: rgba(255, 255, 255, 0.96);
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 500;
  flex: none;
  user-select: none;
  -webkit-user-select: none;
  letter-spacing: 0.5px;
  overflow: hidden;
  /* 内高光 + 底部阴影，做出「玻璃珠」的立体感 */
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.4),
    inset 0 -2px 6px rgba(0, 0, 0, 0.16),
    0 4px 12px -4px rgba(0, 0, 0, 0.5);
  text-shadow: 0 1px 2px rgba(0, 0, 0, 0.16);
}

.photo {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.online {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 11px;
  height: 11px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.28);
  border: 2px solid #0a0e16;
  transition: background 0.2s, box-shadow 0.2s;
}

.online.on {
  background: var(--accent);
  box-shadow: 0 0 8px rgba(52, 211, 156, 0.7);
}
</style>
