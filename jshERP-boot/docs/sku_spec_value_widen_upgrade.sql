-- 套餐 SKU 开始写入 sku_spec 后，单个规格串可能超过原 varchar(50) 长度
-- 统一放宽到 varchar(200)，与 sku.spec_summary 的展示长度保持兼容
ALTER TABLE `sku_spec`
    MODIFY COLUMN `spec_value` varchar(200) NOT NULL COMMENT '规格值';

-- 一次性修复标志表：写入 audit/apply 后重启应用触发修复，执行完成后应用自动清空
CREATE TABLE IF NOT EXISTS `sku_repair_flag` (
    `mode` varchar(20) NOT NULL COMMENT 'audit/apply',
    PRIMARY KEY (`mode`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='SKU规格一次性修复开关';
