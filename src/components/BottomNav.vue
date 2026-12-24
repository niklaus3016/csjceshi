<template>
  <div class="fixed bottom-0 left-0 right-0 bg-black/40 backdrop-blur-xl border-t border-white/5 py-3 px-6 z-50" style="padding-bottom: calc(3px + var(--safe-area-inset-bottom)); height: calc(60px + var(--safe-area-inset-bottom));">
    <div class="flex items-center justify-around">
      <router-link
        to="/"
        class="flex flex-col items-center transition-all duration-300"
        :class="$route.path === '/' ? 'text-emerald-400 scale-105' : 'text-zinc-400 hover:text-zinc-300'"
      >
        <TrendingUp class="w-6 h-6 mb-1" />
        <span class="text-xs font-medium">电子手工</span>
      </router-link>
      <router-link
        to="/douyin-mall"
        class="flex flex-col items-center transition-all duration-300"
        :class="$route.path === '/douyin-mall' ? 'text-emerald-400 scale-105' : 'text-zinc-400 hover:text-zinc-300'"
      >
        <ShoppingBag class="w-6 h-6 mb-1" />
        <span class="text-xs font-medium">抖音精选</span>
      </router-link>
      <router-link
        to="/live-promo"
        class="flex flex-col items-center transition-all duration-300"
        :class="$route.path === '/live-promo' ? 'text-emerald-400 scale-105' : 'text-zinc-400 hover:text-zinc-300'"
      >
        <Radio class="w-6 h-6 mb-1" />
        <span class="text-xs font-medium">直播间</span>
      </router-link>
      <router-link
        to="/activity-promo"
        class="flex flex-col items-center transition-all duration-300"
        :class="$route.path === '/activity-promo' ? 'text-emerald-400 scale-105' : 'text-zinc-400 hover:text-zinc-300'"
      >
        <Megaphone class="w-6 h-6 mb-1" />
        <span class="text-xs font-medium">活动页</span>
      </router-link>
    </div>
  </div>
</template>

<script setup lang="ts">
import { TrendingUp, ShoppingBag, Radio, Megaphone } from 'lucide-vue-next';
</script>
