<template>
  <div class="min-h-screen bg-gradient-to-br from-zinc-900 via-black to-zinc-900 text-white">
    <!-- 顶部标题栏 -->
    <div class="sticky top-0 z-40 bg-black/60 backdrop-blur-xl border-b border-white/5 px-4 py-3" style="padding-top: calc(12px + var(--safe-area-inset-top));">
      <div class="flex items-center justify-between">
        <div class="flex items-center gap-2">
          <ShoppingBag class="w-6 h-6 text-red-500" />
          <h1 class="text-lg font-bold">抖音精选</h1>
        </div>
        <router-link to="/cps-orders" class="flex items-center gap-1 bg-white/5 border border-white/10 rounded-full px-3 py-1.5 active:bg-white/10 transition-colors">
          <ReceiptText class="w-4 h-4 text-zinc-300" />
          <span class="text-xs text-zinc-300">订单</span>
        </router-link>
      </div>
    </div>

    <!-- 内容区 -->
    <div class="px-4 py-4 pb-24">
      <!-- 商品网格：products 数组维护商品数据 -->
      <div v-if="products.length > 0" class="grid grid-cols-2 gap-3">
        <div
          v-for="item in products"
          :key="item.id"
          class="bg-white/5 rounded-xl overflow-hidden border border-white/10 active:scale-95 transition-transform"
          @click="openProduct(item)"
        >
          <div class="aspect-square bg-zinc-800 overflow-hidden">
            <div v-if="item.images && item.images.length > 0" class="w-full h-full flex overflow-x-auto snap-x snap-mandatory scrollbar-hide">
              <img
                v-for="(img, idx) in item.images"
                :key="idx"
                :src="img"
                class="w-full h-full object-cover flex-shrink-0 snap-center"
                @click.stop="openProduct(item)"
              />
            </div>
            <div v-else class="w-full h-full flex items-center justify-center">
              <ShoppingBag class="w-10 h-10 text-zinc-600" />
            </div>
            <div v-if="item.images && item.images.length > 1" class="flex justify-center gap-1 py-1 bg-black/40">
              <span v-for="(_, idx) in item.images" :key="idx" class="w-1 h-1 rounded-full bg-white/40"></span>
            </div>
          </div>
          <div class="p-2.5">
            <p class="text-xs text-zinc-200 line-clamp-2 leading-snug">{{ item.title }}</p>
            <div class="mt-2 flex items-baseline gap-1.5">
              <span class="text-red-500 text-xs">¥</span>
              <span class="text-red-500 text-lg font-bold">{{ item.price }}</span>
              <span v-if="item.originalPrice" class="text-zinc-500 text-[10px] line-through">¥{{ item.originalPrice }}</span>
            </div>
            <div class="mt-1.5 flex items-center gap-1">
              <span v-if="item.commission" class="bg-red-500/15 text-red-400 text-[10px] px-1.5 py-0.5 rounded">佣金 {{ item.commission }}</span>
              <span v-if="item.originalPrice" class="bg-emerald-500/15 text-emerald-400 text-[10px] px-1.5 py-0.5 rounded">券后价</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 空状态占位：待上架商品 -->
      <div v-else class="flex flex-col items-center justify-center py-24 text-center">
        <div class="w-20 h-20 rounded-full bg-white/5 flex items-center justify-center mb-4">
          <ShoppingBag class="w-10 h-10 text-zinc-600" />
        </div>
        <p class="text-zinc-400 text-sm font-medium">商品上架中</p>
        <p class="text-zinc-600 text-xs mt-1">精选好物即将上线，敬请期待</p>
      </div>
    </div>

    <BottomNav />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { ShoppingBag, ReceiptText } from 'lucide-vue-next';
import CsjAd from '../plugins/CsjAdPlugin';
import BottomNav from '../components/BottomNav.vue';

// CPS 商品数据：link 填电商联盟转链后的 Zlink（https://v.buydouke.com/...）
interface CpsProduct {
  id: string;
  title: string;
  images?: string[];      // 推广图片（public/products/ 下）
  price: string;          // 券后价/售价
  originalPrice?: string; // 划线原价
  commission?: string;    // 佣金比例
  link: string;
}

const products = ref<CpsProduct[]>([
  {
    id: 'p1',
    title: '【加厚贴片】海澜之家小火保暖内衣套装10A抗菌男士秋冬秋衣秋裤冬',
    images: ['/products/p1-1.jpg', '/products/p1-2.jpg', '/products/p1-3.jpg', '/products/p1-4.jpg', '/products/p1-5.jpg'],
    price: '89.90',
    originalPrice: '109.90',
    commission: '16.99%',
    link: 'https://v.buydouke.com/exjFnYszDJs/',
  },
  {
    id: 'p2',
    title: '10A级抗菌油利除吸水清洁巾小抹布厨房擦手巾家用多功能清洁布',
    images: ['/products/p2-1.jpg'],
    price: '6.90',
    commission: '33.99%',
    link: 'https://z.douyin.com/Ji9eew3f',
  },
  {
    id: 'p3',
    title: '卡斯丽/5支莫兰迪成人宽头软毛独立超细柔软高档家用套装细丝牙刷',
    images: ['/products/p3-1.jpg'],
    price: '9.90',
    commission: '32.29%',
    link: 'https://z.douyin.com/J09JqgwJ',
  },
  {
    id: 'p4',
    title: 'PS Board/磐写儿童液晶手写板益智玩具绘画板无尘涂鸦炫彩小黑板',
    images: ['/products/p4-1.jpg'],
    price: '9.95',
    commission: '25.49%',
    link: 'https://z.douyin.com/J9JoqIad',
  },
  {
    id: 'p5',
    title: '适用vivoY500i手机壳V2531A透明voviy500i镜头保护软壳硅胶新款潮',
    images: ['/products/p5-1.jpg'],
    price: '3.99',
    originalPrice: '8.99',
    commission: '8.49%',
    link: 'https://v.buydouke.com/c6x7PLcSFY4/',
  },
]);

const openProduct = async (item: CpsProduct) => {
  if (!item.link) return;
  // APK 内走原生 Intent 拉起系统浏览器（浏览器可转拉抖音 App），Web 预览兜底 window.open
  try {
    await CsjAd.openExternalUrl({ url: item.link });
  } catch {
    window.open(item.link, '_blank');
  }
};
</script>

<style scoped>
.scrollbar-hide::-webkit-scrollbar { display: none; }
.scrollbar-hide { scrollbar-width: none; }
</style>
