# Tasks：销售报表销售单卡片 头部信息上移 + 操作按钮

1. 后端：`findSaleItemList` 返回 billId、status
   - [x] DepotHeadMapperEx.xml 的 select 增加 `dh.id billId, dh.status status`
   - [x] SaleItemReportVo 增加 billId / status 字段与 getter/setter

2. 前端：SaleReportSheet.vue 卡片结构调整
   - [x] 新增卡片顶部 `sr-bill__head`（单号/日期/开单人），删除原 `sr-bill__foot`
   - [x] 底部改为 `sr-bill__actions`：审核/反审核、打印小票、发货
   - [x] bills 分组补充 billId、status
   - [x] 根节点挂载 receiptPrintModal、deliveryPrintModal

3. 前端：动作实现
   - [x] billSetStatus：/depotHead/batchSetStatus + 确认框 + 刷新
   - [x] printReceipt：详情 + extractRetailSaleValues/extractReceiptRows + 快照 + openByType('receipt')
   - [x] deliverBill：详情 + getDetailList + extractDeliveryValues/extractDeliveryRows + 快照 + openByType('delivery')
   - [x] 补齐 import 与样式

4. 验证
   - [x] 前端 `npm.cmd run build` 通过（不部署）
   - [x] 后端 `mvn.cmd clean package -DskipTests` 通过（不部署）

5. 汇报结果，等待用户明确“部署”指令后再发布
