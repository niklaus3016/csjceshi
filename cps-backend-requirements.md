# 穿山甲电商联盟 CPS 后端对接需求文档

> 版本：v1.0（2026-12-24）
> 背景：App（Capacitor/Vue，Android）已上线"抖音精选"CPS 商品推广页，需要后端对接穿山甲电商联盟 API，实现订单同步、订单查询、（二期）商品转链与用户归因。
> 优先级：**一期只做订单同步与订单查询**；转链归因二期再做。

---

## 一、账号与密钥（安全要求最高优先级）

| 项 | 值 | 说明 |
|---|---|---|
| 媒体平台主账号 user_id | `326729` | 光年跃迁（温州）科技有限公司 |
| 子账号 role_id | `326729` | 超管角色（role_id = user_id） |
| 应用 app_id | `5947876` | 应用名"回序梦境"，电商 CPS 渠道 pg_ceshi01（渠道ID 94009） |
| secure_key | **不写入本文档** | 后端自行登录 union.csjplatform.com → 接入与测试 → 电商联盟接入 → API → 底部"查看 security-key"获取（RoleID 326729），或由管理员**线下单独**发送 |

**安全红线**：
1. secure_key 只能存放在服务端环境变量或密钥管理服务，**严禁**出现在代码仓库、日志、APK、前端任何位置；
2. 所有穿山甲 API 调用必须发生在后端，App 客户端只与我们的后端通信；
3. 如疑似泄露，立即在媒体平台重置密钥。

---

## 二、穿山甲 CPS API 公共规格（已实测验证）

- **协议**：HTTPS POST，`Content-Type: application/json`
- **域名**：`https://ecom.pangolin-sdk-toutiao.com`
- **签名**（MD5，已实测通过）：

```
sign_str = "app_id={app_id}&data={data}&req_id={req_id}&timestamp={timestamp}" + secure_key
sign = md5_hex(sign_str)   # data 为 JSON 序列化后的字符串，拼接时原样使用
```

- **请求 body 结构**：

```json
{
  "app_id": "5947876",
  "sign_type": "MD5",
  "version": "1",
  "timestamp": 1710000000,          // 秒级时间戳，与服务器相差 >10 分钟会报错
  "req_id": "uuid-v4",              // 每次请求唯一，便于排查
  "sign": "md5hex...",
  "data": "{\"...业务参数...}"       // 注意：data 是 JSON 字符串，不是 JSON 对象
}
```

- **data 里必须带**：`user_id: 326729`、`role_id: 326729`（数字型）
- **响应**：`{ "code": 0, "desc": "", "data": {...} }`；code=0 成功
- **实测踩坑记录**（少走弯路）：
  - 订单接口路径是 `/order/search`（不是 /order/list）；
  - `cursor` 必须传**字符串** `"0"`（Go 结构体是 string 类型，传数字会报 unmarshal error）；
  - 网关对不存在的路径返回 TLB 404（HTML），对存在路径返回业务 JSON。

---

## 三、一期需求：订单同步 + 订单查询

### F1 订单同步定时任务

**调穿山甲 `/order/search`，把订单落到本地库，供 App 查询。**

接口 data 参数（完整）：

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| size | int | 是 | 1~50 |
| cursor | string | 是 | 首次 `"0"`，之后用上次响应返回的 cursor；返回 `""` 表示拉完 |
| start_time | int | 是 | 支付/更新时间起点（秒，北京时间） |
| end_time | int | 是 | 终点；**区间 ≤ 90 天** |
| order_type | int | 是 | `1`-商品分销订单 `2`-直播间分销订单 `3`-活动类型订单（我们目前只用 1，建议三个都拉） |
| time_type | string | 否 | `pay`-按支付时间（默认）；**`update`-按订单状态更新时间（增量同步必须用这个，否则拿不到退款/结算状态变化）** |
| order_ids | string[] | 否 | 按单号精确查，最多 10 个；传了则忽略时间参数 |
| access_type | int | 否 | 默认 1（API 接入），建议不传 |

**同步策略**：
1. 增量同步：每隔 10~15 分钟跑一次，`time_type=update`，窗口取"上次同步成功时间 ~ 当前"（首次可回溯 90 天）；
2. 游标翻页：`cursor` 从 `"0"` 开始循环拉，直到返回 `""`；
3. 三个 order_type 分别拉（1 必拉，2/3 建议拉）；
4. **幂等写入**：以 `order_id` 为唯一键 upsert（订单状态会变化，重复拉到同一单要覆盖更新，不能重复插入）；
5. 记录每次同步的游标位置和时间窗口，失败可重试；
6. 兜底：每天跑一次 `time_type=pay` 全量对账（近 7 天窗口），防止增量漏单。

**订单表建议结构**（按穿山甲返回字段建，全部保留）：

```sql
CREATE TABLE cps_orders (
  order_id            VARCHAR(64) PRIMARY KEY,   -- 订单号
  app_id              VARCHAR(32),
  product_id          VARCHAR(64),
  product_name        VARCHAR(256),
  product_img         VARCHAR(512),
  media_type_name     VARCHAR(32),   -- Live-直播间 / ProductDetail-商品详情 / ActivityMaterial-活动页
  total_pay_amount    BIGINT,        -- 总付款金额，单位分
  pay_goods_amount    BIGINT,        -- 预估结算金额，单位分
  estimated_commission BIGINT,       -- 预估佣金，单位分
  ads_real_commission BIGINT,        -- 实际可结算佣金，单位分（分佣以它为准）
  split_rate          BIGINT,        -- 推广费率，万分之一（10 = 0.10%）
  estimated_tech_service_fee BIGINT, -- 预估技术服务费
  flow_point          VARCHAR(16),   -- 见下方状态模型
  after_sales_status  INT,           -- 1-无售后 2-产生退款
  pay_success_time    VARCHAR(32),
  confirm_time        VARCHAR(32),
  settle_time         VARCHAR(32),
  refund_time         VARCHAR(32),
  update_time         VARCHAR(32),
  external_info       VARCHAR(256),  -- 转链时上传的自定义参数（二期归因用，先原样保存）
  pid                 VARCHAR(64),
  shop_id             BIGINT,
  shop_name           VARCHAR(128),
  item_num            INT,
  ads_attribution     VARCHAR(16),   -- intersect-跨播 / directIn-直推
  author_account      VARCHAR(128),  -- 直播间达人昵称（仅直播间订单）
  created_at          DATETIME,
  updated_at          DATETIME
);
```

### F2 订单状态模型（业务判断标准）

| flow_point | 含义 | 业务动作 |
|---|---|---|
| `PAY_SUCC` | 支付完成 | 展示"待确认"；**此时不可发分销奖励** |
| `CONFIRM` | 确认收货 | 展示"已收货"；仍不可结算 |
| `SETTLE` | 商家确定结算佣金 | **`ads_real_commission` 锁定，此时才可给下级分佣/发奖励** |
| `REFUND` | 退款 | 展示"已退款"；分销奖励不发或追回 |
| `after_sales_status=2` | 产生退款（辅助字段） | 同上，与 flow_point=REFUND 交叉校验 |

**注意**：预估佣金 `estimated_commission` 会变，分佣结算一律以 `SETTLE` 状态时的 `ads_real_commission` 为准。

### F3 订单查询 API（给我们 App 用）

App"订单中心"页面需要，建议接口（具体可按后端现有规范调整）：

1. `GET /api/cps/orders?cursor=&status=&page_size=20` —— 当前登录用户的订单列表（带状态筛选），返回字段：商品图、商品名、付款金额（分→元）、预估佣金、状态、各时间节点；
2. `GET /api/cps/orders/summary` —— 汇总：累计订单数、累计预估佣金、累计可结算佣金、退款数；
3. 鉴权沿用现有体系（登录态/employeeId）。

> 二期做用户归因后，订单与用户的关联方式：转链时传的 `external_info` 会在订单记录里原样回传，届时用它把订单挂到具体用户（employeeId）名下。一期先按"渠道总订单"展示。

---

## 四、二期需求（本次不实现，架构预留）

### F4 商品转链服务（用户级归因）

1. 后端调用穿山甲**转链接口**（见官方文档《穿山甲电商联盟-抖音电商CPS接口文档 202412 更新》，PDF：`https://lf3-plat.pglstatp-toutiao.com/obj/union-platform/4fe7ed9a3961d8c88b9611469ae047f6.pdf`），入参 product_id + **external_info（传 employeeId）**；
2. App 抖音精选页商品点击 → 调我们后端转链接口 → 返回该用户专属推广链接（Zlink/口令/Deeplink）；
3. 这样每笔订单都会带 external_info，订单同步时自动归属到用户。

### F5 商品库

- `/product/search` 批量拉 CPS 商品（已实测：当前返回 `100011 暂无业务权限`，**需要在联盟后台确认商品接口权限已开通**，可能需要通过考核或工单申请）；
- App 商品列表由后端下发，替代目前前端硬编码的商品。

---

## 五、验收标准（一期）

1. 定时任务稳定运行，连续 3 天无漏单（与联盟后台【订单查询】页面人工比对一致）；
2. 同一订单重复同步不产生重复记录；状态变化（支付→收货→结算/退款）能在 15 分钟内同步到本地库；
3. App 订单中心页能正确展示订单列表与状态标签；
4. secure_key 未出现在任何代码仓库/日志/APK 中。

## 六、参考文档

1. 订单接口文档（专门）：`https://lf3-plat.pglstatp-toutiao.com/obj/union-platform/05db6eb8048872166a4d0309b91aa7f6.pdf`
2. CPS 完整接口文档 202412：`https://lf3-plat.pglstatp-toutiao.com/obj/union-platform/4fe7ed9a3961d8c88b9611469ae047f6.pdf`
3. 业务介绍与结算规则：`https://www.csjplatform.com/supportcenter/26630`
4. 结算流程：每月第 10 个工作日左右对"可结算"订单生成结算单，后台【结算-结算管理-其他结算】签约 + 开票。
