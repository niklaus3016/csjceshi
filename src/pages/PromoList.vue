<template>
  <div class="min-h-screen bg-gradient-to-br from-zinc-900 via-black to-zinc-900 text-white">
    <!-- 顶部标题栏 -->
    <div class="sticky top-0 z-40 bg-black/60 backdrop-blur-xl border-b border-white/5 px-4 py-3" style="padding-top: calc(12px + var(--safe-area-inset-top));">
      <div class="flex items-center justify-between">
        <div class="flex items-center gap-2">
          <component :is="config.icon" class="w-6 h-6" :class="config.iconColor" />
          <h1 class="text-lg font-bold">{{ config.title }}</h1>
        </div>
        <router-link to="/cps-orders" class="flex items-center gap-1 bg-white/5 border border-white/10 rounded-full px-3 py-1.5 active:bg-white/10 transition-colors">
          <ReceiptText class="w-4 h-4 text-zinc-300" />
          <span class="text-xs text-zinc-300">订单</span>
        </router-link>
      </div>
    </div>

    <!-- 内容区 -->
    <div class="px-4 py-4 pb-24">
      <div v-if="config.items.length > 0" class="space-y-3">
        <div
          v-for="item in config.items"
          :key="item.id"
          class="bg-white/5 rounded-xl overflow-hidden border border-white/10 active:scale-[0.98] transition-transform flex gap-3 p-3"
          @click="openItem(item)"
        >
          <div class="w-20 h-20 rounded-lg bg-zinc-800 flex-shrink-0 overflow-hidden flex items-center justify-center">
            <img v-if="item.image" :src="item.image" class="w-full h-full object-cover" />
            <component :is="config.icon" v-else class="w-8 h-8 text-zinc-600" />
          </div>
          <div class="flex-1 min-w-0 flex flex-col justify-between">
            <div>
              <p class="text-sm text-zinc-100 line-clamp-2 leading-snug">{{ item.title }}</p>
              <p v-if="item.subtitle" class="text-[10px] text-zinc-500 mt-1 truncate">{{ item.subtitle }}</p>
            </div>
            <div class="flex items-center justify-between mt-1.5">
              <span v-if="item.commission" class="bg-red-500/15 text-red-400 text-[10px] px-1.5 py-0.5 rounded">佣金 {{ item.commission }}</span>
              <span class="text-[10px] text-zinc-500">{{ config.actionText }} ›</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-else class="flex flex-col items-center justify-center py-24 text-center">
        <div class="w-20 h-20 rounded-full bg-white/5 flex items-center justify-center mb-4">
          <component :is="config.icon" class="w-10 h-10 text-zinc-600" />
        </div>
        <p class="text-zinc-400 text-sm font-medium">{{ config.emptyTitle }}</p>
        <p class="text-zinc-600 text-xs mt-1">{{ config.emptyHint }}</p>
      </div>
    </div>

    <BottomNav />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { Radio, Megaphone, ReceiptText } from 'lucide-vue-next';
import CsjAd from '../plugins/CsjAdPlugin';
import BottomNav from '../components/BottomNav.vue';

// 推广链接数据：link 填联盟后台「立即推广」复制的 Zlink
interface PromoItem {
  id: string;
  title: string;
  subtitle?: string;   // 直播间：达人/店铺；活动页：活动名称
  image?: string;      // 推广图片（public/promo/ 下）
  commission?: string;
  link: string;
}

const props = defineProps<{ kind: 'live' | 'activity' }>();

// 直播间分销（order_type=2）数据
const liveItems: PromoItem[] = [
  {
    id: 'live1',
    title: '德佑官方旗舰店直播间',
    subtitle: '直播间转链 · 全程跟单计费',
    link: 'https://z.douyin.com/lJ9JgQsP',
  },
];

// 活动页分销（order_type=3）数据
const activityItems: PromoItem[] = [
  {
    id: 'act1',
    title: '抖音活动会场',
    subtitle: '活动页转链',
    link: 'https://z.douyin.com/IJ9JvxUd',
  },
  {
    id: 'act2',
    title: '抖音活动会场 2',
    subtitle: '活动页转链',
    link: 'https://z.douyin.com/J9J7O4wK',
  },
];

const config = computed(() => props.kind === 'live'
  ? {
      title: '直播间分销',
      icon: Radio,
      iconColor: 'text-pink-500',
      actionText: '进入直播间',
      emptyTitle: '暂无直播',
      emptyHint: '直播间推广链接接入后，这里会展示可进入的直播间',
      items: liveItems,
    }
  : {
      title: '活动页分销',
      icon: Megaphone,
      iconColor: 'text-orange-500',
      actionText: '进入活动页',
      emptyTitle: '暂无活动',
      emptyHint: '活动页推广链接接入后，这里会展示活动会场',
      items: activityItems,
    });

const openItem = async (item: PromoItem) => {
  if (!item.link) return;
  try {
    await CsjAd.openExternalUrl({ url: item.link });
  } catch {
    window.open(item.link, '_blank');
  }
};
</script>

<style scoped>
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
