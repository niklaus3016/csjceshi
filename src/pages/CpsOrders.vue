<template>
  <div class="min-h-screen bg-gradient-to-br from-zinc-900 via-black to-zinc-900 text-white">
    <!-- 顶部标题栏 -->
    <div class="sticky top-0 z-40 bg-black/60 backdrop-blur-xl border-b border-white/5" style="padding-top: var(--safe-area-inset-top);">
      <div class="flex items-center gap-3 px-4 py-3">
        <button @click="$router.back()" class="p-1 -ml-1 active:scale-90 transition-transform">
          <ChevronLeft class="w-6 h-6" />
        </button>
        <h1 class="text-lg font-bold flex-1">推广订单</h1>
        <button @click="refresh" class="p-1 active:scale-90 transition-transform" :class="{ 'animate-spin': loading }">
          <RefreshCw class="w-5 h-5 text-zinc-400" />
        </button>
      </div>
      <!-- 状态 Tab -->
      <div class="flex gap-1 px-4 pb-2">
        <button
          v-for="tab in STATUS_TABS"
          :key="tab.value"
          class="px-3 py-1.5 rounded-full text-xs font-medium transition-all"
          :class="activeTab === tab.value
            ? 'bg-red-500 text-white'
            : 'bg-white/5 text-zinc-400 active:bg-white/10'"
          @click="switchTab(tab.value)"
        >{{ tab.label }}</button>
      </div>
      <!-- 来源筛选 -->
      <div class="flex gap-1 px-4 pb-2">
        <button
          v-for="tab in MEDIA_TABS"
          :key="tab.value"
          class="px-2.5 py-1 rounded-full text-[11px] transition-all"
          :class="activeMedia === tab.value
            ? 'bg-white/15 text-white border border-white/25'
            : 'bg-white/5 text-zinc-500 border border-transparent active:bg-white/10'"
          @click="switchMedia(tab.value)"
        >{{ tab.label }}</button>
      </div>
    </div>

    <!-- 汇总卡片 -->
    <div class="px-4 pt-4">
      <div class="bg-gradient-to-r from-red-500/15 to-orange-500/10 border border-red-500/20 rounded-2xl p-4">
        <div class="grid grid-cols-3 gap-2 text-center">
          <div>
            <p class="text-zinc-400 text-[10px]">累计订单</p>
            <p class="text-lg font-bold">{{ summary?.total_orders ?? '-' }}</p>
          </div>
          <div>
            <p class="text-zinc-400 text-[10px]">累计预估佣金</p>
            <p class="text-lg font-bold text-orange-400">¥{{ fmt(summary?.estimated_commission_yuan) }}</p>
          </div>
          <div>
            <p class="text-zinc-400 text-[10px]">可结算佣金</p>
            <p class="text-lg font-bold text-emerald-400">¥{{ fmt(summary?.settle_commission_yuan) }}</p>
          </div>
        </div>
        <div class="flex justify-center gap-4 mt-2 pt-2 border-t border-white/10 text-[10px] text-zinc-500">
          <span>已结算 {{ summary?.settled_orders ?? 0 }} 单</span>
          <span>退款 {{ summary?.refund_orders ?? 0 }} 单</span>
        </div>
      </div>
      <p class="text-[10px] text-zinc-600 mt-2 px-1">订单数据每 10 分钟同步一次，非实时；佣金以"已结算"状态为准</p>
    </div>

    <!-- 订单列表 -->
    <div class="px-4 py-3 pb-24 space-y-3">
      <div
        v-for="order in orders"
        :key="order.order_id"
        class="bg-white/5 border border-white/10 rounded-xl p-3 flex gap-3"
      >
        <!-- 商品图 / 来源图标 -->
        <div class="w-16 h-16 rounded-lg bg-zinc-800 flex-shrink-0 overflow-hidden flex items-center justify-center">
          <img v-if="order.product_img && !imgFailed.has(order.order_id)" :src="order.product_img" class="w-full h-full object-cover" @error="imgFailed.add(order.order_id)" />
          <Radio v-else-if="order.media_type_name === 'Live'" class="w-6 h-6 text-pink-500/60" />
          <Megaphone v-else-if="order.media_type_name === 'ActivityMaterial'" class="w-6 h-6 text-orange-500/60" />
          <ShoppingBag v-else class="w-6 h-6 text-zinc-600" />
        </div>
        <!-- 信息 -->
        <div class="flex-1 min-w-0">
          <div class="flex items-start justify-between gap-2">
            <p class="text-xs text-zinc-200 line-clamp-2 leading-snug">{{ orderTitle(order) }}</p>
            <span
              class="text-[10px] px-1.5 py-0.5 rounded flex-shrink-0 font-medium"
              :class="statusClass(order.flow_point)"
            >{{ order.status_text }}</span>
          </div>
          <p class="text-[10px] text-zinc-500 mt-1 truncate flex items-center gap-1">
            <span class="px-1 py-0.5 rounded bg-white/5 text-zinc-400 flex-shrink-0">{{ mediaLabel(order.media_type_name) }}</span>
            <span class="truncate">{{ orderSubtitle(order) }}</span>
          </p>
          <div class="flex items-end justify-between mt-1.5">
            <p class="text-[10px] text-zinc-500">{{ order.pay_success_time || '' }}</p>
            <p class="text-xs">
              <span class="text-zinc-500">佣金 </span>
              <span class="font-bold" :class="order.flow_point === 'SETTLE' ? 'text-emerald-400' : 'text-orange-400'">
                ¥{{ fmt(order.flow_point === 'SETTLE' ? order.ads_real_commission_yuan : order.estimated_commission_yuan) }}
              </span>
            </p>
          </div>
        </div>
      </div>

      <!-- 空状态 -->
      <div v-if="!loading && orders.length === 0" class="flex flex-col items-center justify-center py-20 text-center">
        <div class="w-16 h-16 rounded-full bg-white/5 flex items-center justify-center mb-3">
          <ReceiptText class="w-8 h-8 text-zinc-600" />
        </div>
        <p class="text-zinc-400 text-sm">暂无订单</p>
        <p class="text-zinc-600 text-xs mt-1">用户通过推广链接下单后，10 分钟内同步到这里</p>
      </div>

      <!-- 加载更多 -->
      <button
        v-if="hasMore && !loading"
        class="w-full py-2.5 text-xs text-zinc-400 bg-white/5 rounded-xl active:bg-white/10"
        @click="loadMore"
      >加载更多</button>
      <div v-if="loading" class="flex justify-center py-4">
        <RefreshCw class="w-5 h-5 text-zinc-500 animate-spin" />
      </div>
    </div>

    <BottomNav />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue';
import { ChevronLeft, RefreshCw, ShoppingBag, ReceiptText, Radio, Megaphone } from 'lucide-vue-next';
import BottomNav from '../components/BottomNav.vue';
import {
  getCpsOrders,
  getCpsOrdersSummary,
  type CpsOrder,
  type CpsOrdersSummary,
  type CpsOrderStatus,
  type CpsMediaType,
} from '../api/apiService';

const STATUS_TABS: Array<{ label: string; value: CpsOrderStatus | '' }> = [
  { label: '全部', value: '' },
  { label: '待确认', value: 'PAY_SUCC' },
  { label: '已收货', value: 'CONFIRM' },
  { label: '已结算', value: 'SETTLE' },
  { label: '已退款', value: 'REFUND' },
];

const MEDIA_TABS: Array<{ label: string; value: CpsMediaType | '' }> = [
  { label: '全部来源', value: '' },
  { label: '商品', value: 'ProductDetail' },
  { label: '直播间', value: 'Live' },
  { label: '活动页', value: 'ActivityMaterial' },
];

const PAGE_SIZE = 20;

const orders = ref<CpsOrder[]>([]);
const summary = ref<CpsOrdersSummary | null>(null);
const activeTab = ref<CpsOrderStatus | ''>('');
const activeMedia = ref<CpsMediaType | ''>('');
const cursor = ref<string>('');
const hasMore = ref(false);
const loading = ref(false);
const imgFailed = reactive(new Set<string>());

const fmt = (n?: number) => (typeof n === 'number' ? n.toFixed(2) : '-');

const mediaLabel = (m: string) => {
  switch (m) {
    case 'Live': return '直播';
    case 'ActivityMaterial': return '活动';
    case 'ProductDetail': return '商品';
    default: return '其他';
  }
};

// 直播间订单商品字段可能为空，优先展示达人昵称
const orderTitle = (o: CpsOrder) => {
  if (o.media_type_name === 'Live') return o.author_account || o.product_name || '直播间订单';
  if (o.media_type_name === 'ActivityMaterial') return o.product_name || '活动页订单';
  return o.product_name || '未知商品';
};

const orderSubtitle = (o: CpsOrder) => {
  const parts: string[] = [];
  if (o.media_type_name === 'ActivityMaterial' && o.material_id) parts.push(`活动 ${o.material_id}`);
  if (o.shop_name) parts.push(o.shop_name);
  if (o.item_num > 1) parts.push(`${o.item_num}件`);
  return parts.join(' · ');
};

const statusClass = (fp: string) => {
  switch (fp) {
    case 'PAY_SUCC': return 'bg-blue-500/15 text-blue-400';
    case 'CONFIRM': return 'bg-amber-500/15 text-amber-400';
    case 'SETTLE': return 'bg-emerald-500/15 text-emerald-400';
    case 'REFUND': return 'bg-zinc-500/15 text-zinc-400';
    default: return 'bg-white/10 text-zinc-400';
  }
};

const loadFirstPage = async () => {
  loading.value = true;
  cursor.value = '';
  try {
    const res = await getCpsOrders(undefined, activeTab.value || undefined, PAGE_SIZE, activeMedia.value || undefined);
    if (res.success && res.data) {
      orders.value = res.data.list;
      hasMore.value = res.data.has_more;
      cursor.value = res.data.next_cursor;
    }
  } finally {
    loading.value = false;
  }
};

const loadSummary = async () => {
  const res = await getCpsOrdersSummary();
  if (res.success && res.data) summary.value = res.data;
};

const switchTab = (v: CpsOrderStatus | '') => {
  if (activeTab.value === v) return;
  activeTab.value = v;
  loadFirstPage();
};

const switchMedia = (v: CpsMediaType | '') => {
  if (activeMedia.value === v) return;
  activeMedia.value = v;
  loadFirstPage();
};

const loadMore = async () => {
  if (loading.value || !hasMore.value) return;
  loading.value = true;
  try {
    const res = await getCpsOrders(cursor.value || undefined, activeTab.value || undefined, PAGE_SIZE, activeMedia.value || undefined);
    if (res.success && res.data) {
      orders.value.push(...res.data.list);
      hasMore.value = res.data.has_more;
      cursor.value = res.data.next_cursor;
    }
  } finally {
    loading.value = false;
  }
};

const refresh = async () => {
  await Promise.all([loadFirstPage(), loadSummary()]);
};

onMounted(refresh);
</script>

<style scoped>
.line-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
</style>
