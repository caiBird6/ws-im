<script setup>
import { computed, ref, watch } from 'vue'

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

/** 字母头像的底色：低饱和大地色，跟暖纸界面同一套调子 */
const GRADIENTS = [
  ['#b58f74', '#9a7055'],
  ['#a89a84', '#8a7a62'],
  ['#9d958c', '#7f756a'],
  ['#b39890', '#946f66'],
  ['#9aa392', '#7a836f'],
  ['#a9a094', '#8a8070'],
  ['#b59c8a', '#957761'],
  ['#8f9a9c', '#6f7a7c'],
  ['#a29299', '#82707a']
]

const colorPair = computed(() => {
  const s = String(props.name || '?')
  let h = 0
  for (let i = 0; i < s.length; i++) h = (h * 131 + s.charCodeAt(i)) % 100000
  return GRADIENTS[h % GRADIENTS.length]
})

const initial = computed(() => String(props.name || '?').slice(0, 1))

/**
 * 图片加载失败时（链接过期 / OSS 403 / 断网）退回首字母，
 * 否则浏览器会画一个破图图标，比没头像还难看。
 */
const broken = ref(false)
watch(
  () => props.src,
  () => {
    broken.value = false
  }
)
const showImg = computed(() => !!props.src && !broken.value)

const style = computed(() => {
  const s = props.size
  return {
    width: s + 'px',
    height: s + 'px',
    background: showImg.value
      ? 'rgba(0, 0, 0, 0.055)'
      : colorPair.value[0],
    fontSize: Math.round(s * 0.4) + 'px',
    borderRadius: Math.round(s * props.radius) + 'px'
  }
})
</script>

<template>
  <div class="avatar" :style="style">
    <img v-if="showImg" :src="src" alt="" class="photo" @error="broken = true" />
    <template v-else>{{ initial }}</template>
    <i v-if="showOnline" class="online" :class="{ on: online }"></i>
  </div>
</template>

<style scoped>
.avatar {
  position: relative;
  color: var(--text);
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
    inset 0 1px 0 rgba(0, 0, 0, 0.11),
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
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #c6c0b4;
  border: 2px solid var(--surface);
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.06);
  transition: background 0.2s, box-shadow 0.2s;
}

.online.on {
  background: var(--online);
  box-shadow: 0 0 0 2px rgba(79, 138, 99, 0.22), 0 0 6px rgba(79, 138, 99, 0.55);
}
</style>
