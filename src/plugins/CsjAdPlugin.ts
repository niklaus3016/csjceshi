import { registerPlugin, PluginListenerHandle } from '@capacitor/core';

export interface CsjAdPlugin {
  loadRewardVideoAd(options: { adId: string; userId?: string; extraData?: string }): Promise<void>;
  showRewardVideoAd(): Promise<void>;
  preloadRewardVideoAd(options: { adIds: string[]; userId?: string; extraData?: string; concurrent?: number; interval?: number }): Promise<void>;
  isReady(): Promise<{ ready: boolean }>;
  isSdkReady(): Promise<{ ready: boolean }>;
  addListener(eventName: string, listenerFunc: (data: any) => void): Promise<PluginListenerHandle>;

  // ===== 抖音商城（SaaS 闭环电商）=====
  /** 激励视频商城：看完广告进商城落地页，浏览/下单返金币（自动 load+show） */
  openMallWithReward(options?: { userId?: string; rewardGold?: number; rewardDuration?: number; slotId?: string }): Promise<any>;
  /** 新插屏商城：直接全屏打开商城落地页，不发奖励（自动 load+show） */
  openMallNoReward(): Promise<any>;
  /** 系统浏览器打开外部链接（CPS 推广链接），由浏览器转拉抖音 App */
  openExternalUrl(options: { url: string }): Promise<void>;
}

const CsjAd = registerPlugin<CsjAdPlugin>('CsjAd', {
  web: () => import('./CsjAdPluginWeb').then(m => new m.CsjAdPluginWeb() as any),
});

export default CsjAd;