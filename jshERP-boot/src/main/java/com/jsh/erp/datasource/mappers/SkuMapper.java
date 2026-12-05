package com.jsh.erp.datasource.mappers;

import com.jsh.erp.datasource.entities.Sku;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SkuMapper {

    int insert(Sku record);

    /**
     * 仅更新规格冗余字段与展示名（由 SkuSpecUtils 生成）
     */
    int updateSpecFields(Sku record);

    /**
     * 更新规格冗余字段，同时把采购/零售/划线价的空值显式写 0（复刻旧 updatePrices 语义）
     */
    int updateSpecFieldsResetPrices(Sku record);

    /**
     * 按主键锁定 SKU 行（包含已软删除行，供套餐复用）
     */
    Sku selectAnyByIdForUpdate(Long id);

    /**
     * 套餐复用：恢复软删除的 SKU 行
     */
    int reviveById(Long id);

    /**
     * 单独更新价格（可为空值，用于清空价格场景）
     */
    int updatePrices(Sku record);

    /**
     * 更新默认SKU标记
     */
    int updateDefaultFlag(@Param("id") Long id, @Param("defaultFlag") String defaultFlag);

    /**
     * 选择性更新扩展字段（空值不覆盖）
     */
    int updateExtendFields(Sku record);

    Sku selectByPrimaryKey(Long id);

    List<Sku> selectBySpuId(@Param("spuId") Long spuId, @Param("tenantId") Long tenantId);

    /**
     * 组合搜索：spec_summary LIKE '%红;L%'（规格名已移除，仅匹配规格值）
     */
    List<Sku> searchBySummary(@Param("spuId") Long spuId,
                              @Param("summary") String summary,
                              @Param("tenantId") Long tenantId);

    /**
     * 软删除（禁止物理删除）
     */
    int softDelete(@Param("id") Long id);
}
