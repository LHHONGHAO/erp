# Spec：销售报表→销售单卡片 头部信息上移 + 操作按钮

日期：2026-12-03　范围：jshERP-web（SaleReportSheet.vue）+ jshERP-boot（findSaleItemList）　状态：待用户确认

## 1. 需求

销售报表弹层（[AnalysisMobile](file:///D:/erp/jshERP-web/src/components/mobile/SaleReportSheet.vue) 首页「今日销售」打开的销售报表）中的销售单卡片调整：

1. 卡片底部的「单号 / 日期 / 开单人」整行上移到**卡片顶部**。
2. 原单号所在的底部位置，改为操作按钮行：「审核」「打印小票」「发货」（审核状态为已审核时显示「反审核」）。
3. 示例单据：LS261201019。

## 2. 现状与证据

- 卡片模板 [SaleReportSheet.vue:43-81](file:///D:/erp/jshERP-web/src/components/mobile/SaleReportSheet.vue#L43-L81)：商品行 → 单据汇总 → 底部 `sr-bill__foot`（单号/日期/开单人）；无任何按钮。
- 数据来源：`GET /depotHead/findSaleItemList`，后端 [DepotHeadController.java:274-294](file:///D:/erp/jshERP-boot/src/main/java/com/jsh/erp/controller/DepotHeadController.java#L274-L294)，SQL [DepotHeadMapperEx.xml:210-237](file:///D:/erp/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapperEx.xml#L210-L237)，VO [SaleItemReportVo.java](file:///D:/erp/jshERP-boot/src/main/java/com/jsh/erp/datasource/vo/SaleItemReportVo.java)。
  - 当前只返回 number/operTime/userName/mname/sku/imgName/operNumber/unitPrice/realUnitPrice/costPrice，**缺 billId、status**，审核动作无法定位单据与判断状态。
- 可复用实现：
  - 审核：[RetailOutList.vue:656-674](file:///D:/erp/jshERP-web/src/views/bill/RetailOutList.vue#L656-L674) `mobileSetStatus` → `postAction('/depotHead/batchSetStatus', {status, ids: id + ','})`，成功后刷新列表。
  - 发货：[RetailOutList.vue:620-654](file:///D:/erp/jshERP-web/src/views/bill/RetailOutList.vue#L620-L654) `mobileDeliver/openDeliveryPrint`：`findBillDetailByNumber({number})` 取主表 → `/depotItem/getDetailList` 取明细 → `extractDeliveryValues/extractDeliveryRows` → `saveLabelEditSnapshot({type:'delivery'})` → `LabelPrintModal.openByType('delivery')`。
  - 小票：[RetailSaleOrderList.vue:1048-1082](file:///D:/erp/jshERP-web/src/views/bill/RetailSaleOrderList.vue#L1048-L1082) `openReceiptPrint`：`extractRetailSaleValues/extractReceiptRows` → `saveLabelEditSnapshot({type:'receipt'})` → `openByType('receipt')`。
  - 弹层层级：MobileModalPage z-index 2900，LabelPrintModal 最高 3002，可直接叠加在销售报表演层之上。

## 3. 方案（决策已定）

### 3.1 后端：补充 billId、status（2 个文件）

- [DepotHeadMapperEx.xml](file:///D:/erp/jshERP-boot/src/main/resources/mapper_xml/DepotHeadMapperEx.xml#L210-L237) `findSaleItemList`：
  - 增加 `dh.id billId, dh.status status`（放 select 首列，别名与 VO 字段一致）。
- [SaleItemReportVo.java](file:///D:/erp/jshERP-boot/src/main/java/com/jsh/erp/datasource/vo/SaleItemReportVo.java)：
  - 增加 `private Long billId;`（getter/setter）与 `private String status;`（getter/setter，与 `dh.status` 字段类型一致，按 String 处理，兼容 '0'/'1'）。

### 3.2 前端：卡片结构与按钮（仅改 SaleReportSheet.vue）

1. 模板：
   - 卡片顶部新增 `div.sr-bill__head`：单号（加粗）、日期、开单人（`开单人：{{ bill.userName || '-' }}`），样式沿用原 `sr-bill__foot` 的字号/颜色/换行，边框改为底部细分隔线与下方商品行区隔。
   - 移除原 `sr-bill__foot` 行，改为 `div.sr-bill__actions`：
     - `审核`（`bill.status === '0'`，`type="primary"`）/ `反审核`（其余状态）→ `billSetStatus(bill, 1|0)`
     - `打印小票` → `printReceipt(bill)`
     - `发货` → `deliverBill(bill)`
     - 按钮 `size="small"`，右对齐排列，`@click` 不冒泡影响卡片。
2. `bills` 分组时补充 `billId: row.billId`、`status: row.status`（同单号取首行）。
3. 模板根节点追加两个打印弹层（与 RetailOutList/RetailSaleOrderList 一致）：
   - `<label-print-modal ref="receiptPrintModal" />`
   - `<label-print-modal ref="deliveryPrintModal" />`
4. `billSetStatus(bill, status)`：
   - 前置 `$confirm`（文案：是否审核/反审核该单据）；
   - `postAction('/depotHead/batchSetStatus', { status, ids: bill.billId + ',' })`；
   - 成功 `$message.success` + `loadData()`；`res.data` 有 message 时 `$message.warning`。

5. `printReceipt(bill)`（按单号取详情后组装小票快照）：
   - `findBillDetailByNumber({ number: bill.number })` 取 `detail`（失败则用 bill 自身字段兜底）；
   - `extractRetailSaleValues({ number, date: bill.operTime, memberName: detail.organName || '', depotName: detail.depotName || '', payType: detail.payType || '', qtyTotal: billQty(bill), goodsAmount: fmt(billRetail(bill)), discount: billDiscountText(bill), discountAmount: fmt(max(0, 零售-结算)), amountTotal: fmt(billSettle(bill)), items: 映射后的明细 })`；
   - 明细映射：`{ name: row.mname, operNumber, unitPrice, realUnitPrice, sku }`；
   - `extractReceiptRows(items, { specLines: item => specObjects(item), settle: item => realUnitPrice * operNumber })`；
     `specObjects`：解析 `sku` JSON 数组为 `[{label: name, value}]`，非 JSON 时 `[{label:'', value: sku}]`；
   - `saveLabelEditSnapshot({ type:'receipt', number, values, rows })` → `$nextTick` 后 `receiptPrintModal.openByType('receipt')`。

6. `deliverBill(bill)`（与 RetailOutList 移动端发货一致）：
   - `findBillDetailByNumber({ number })` 合并主表字段；
   - `getAction('/depotItem/getDetailList', { headerId: bill.billId, mpList: getMpListShort(Vue.ls.get('materialPropertyList')), linkType:'basic', isReadOnly:'0' })` 取明细（失败回退空数组并提示）；
   - `extractDeliveryValues({ bill: Object.assign({}, bill, detail), member: { contacts: detail.contacts, telephone: detail.telephone, address: detail.address }, items })`；
   - `extractDeliveryRows(items, { spec: item => getSpecDisplay(item).split('\n').join('/') })`；
   - `saveLabelEditSnapshot({ type:'delivery', number, values, rows })` → `deliveryPrintModal.openByType('delivery')`。
   - 明细加载中/失败给出 `$message` 提示，不打开空打印页。

7. 新增 import：
   - `postAction`（@/api/manage）、`Vue`、`getMpListShort`（@/utils/util）、`findBillDetailByNumber`（@/api/api）、`LabelPrintModal`（@/views/material/labelPrint）、`extractDeliveryValues, extractDeliveryRows`（deliveryForm）、`extractRetailSaleValues, extractReceiptRows`（retailSaleFormFields）、`saveLabelEditSnapshot`、`getSpecDisplay`。

### 3.3 样式

- 新增 `.sr-bill__head`（12px、#666/#999、flex wrap、下边框 #f0f0f0、底部 8px padding）；单号加粗 #333 13px。
- `.sr-bill__foot` 删除或改为 `.sr-bill__actions`（flex end、gap 8px、上边框 #f0f0f0、padding-top 10px）。

### 不改动

- 日期区间选择、汇总卡片、按单号分组逻辑、商品行展示。
- 后端其它接口、打印模板/快照模块（沿用现有类型与提取器）。

## 4. 验证

1. 前端构建：node16 加入 PATH 后 `npm.cmd run build`（jshERP-web，含 mobile 子包），只构建不部署。
2. 后端构建：`mvn.cmd clean package -DskipTests`（jshERP-boot），只构建不部署；确认 VO/XML 编译通过。
3. 功能自检（构建产物本地/部署后人工验收，部署须用户明确指令）：
   - 销售报表卡片顶部显示 单号/日期/开单人，底部为三个按钮；
   - 未审核单显示「审核」，点击确认后单据状态变为已审核并刷新数据；
   - 「打印小票」打开小票打印预览，内容含单号、商品行、金额合计；
   - 「发货」打开发货单打印预览，含收货人/电话/地址与商品明细；
   - 已审核单显示「反审核」，操作后回退状态。
