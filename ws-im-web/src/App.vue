<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import TabBar from '@/components/TabBar.vue'

const route = useRoute()

const TABS = ['chats', 'chat', 'contacts', 'mine']
const showTab = computed(() => TABS.includes(route.name))
</script>

<template>
  <div class="app">
    <router-view v-slot="{ Component }">
      <transition name="page" mode="out-in">
        <component :is="Component" class="page" :class="{ 'no-dock': !showTab }" />
      </transition>
    </router-view>

    <TabBar v-if="showTab" />
  </div>
</template>

<style scoped>
.app {
  height: 100%;
  display: flex;
  flex-direction: column;
  padding: 32px 32px 0;
}

.page {
  flex: 1;
  min-height: 0;
  margin-bottom: 104px;
}

/* 没有 Dock 的页面（登录、二级页）不需要给它留位置 */
.page.no-dock {
  margin-bottom: 0;
}

/* 页面切换：轻轻浮上来，不要生硬地闪 */
.page-enter-active,
.page-leave-active {
  transition: opacity 0.22s ease, transform 0.22s cubic-bezier(0.22, 1, 0.36, 1);
}

.page-enter-from {
  opacity: 0;
  transform: translateY(10px) scale(0.995);
}

.page-leave-to {
  opacity: 0;
  transform: translateY(-6px) scale(0.995);
}

@media (max-width: 720px) {
  .app {
    padding: 12px 12px 0;
  }
  .page {
    margin-bottom: 92px;
  }
}
</style>
