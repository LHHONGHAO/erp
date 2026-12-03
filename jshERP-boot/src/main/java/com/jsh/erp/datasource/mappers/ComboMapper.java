package com.jsh.erp.datasource.mappers;

import com.jsh.erp.datasource.entities.Combo;
import com.jsh.erp.datasource.entities.ComboGroup;
import com.jsh.erp.datasource.entities.ComboGroupItem;
import com.jsh.erp.datasource.entities.ComboSku;
import com.jsh.erp.datasource.entities.ComboSkuItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 套餐 Mapper
 * 所有 SQL 显式带 tenant_id，并在 TenantConfig 中跳过租户插件自动拼接。
 */
public interface ComboMapper {

    @Insert("INSERT INTO jsh_combo (name, enabled, tenant_id, delete_flag, create_time) " +
            "VALUES (#{name}, #{enabled}, #{tenantId}, '0', NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertCombo(Combo combo);

    @Update("UPDATE jsh_combo SET name = #{name}, enabled = #{enabled} " +
            "WHERE id = #{id} AND tenant_id = #{tenantId} AND IFNULL(delete_flag, '0') = '0'")
    int updateCombo(Combo combo);

    @Update("UPDATE jsh_combo SET delete_flag = '1' " +
            "WHERE id = #{id} AND tenant_id = #{tenantId}")
    int deleteCombo(@Param("id") Long id, @Param("tenantId") Long tenantId);

    @Select("SELECT id, name, enabled, tenant_id AS tenantId, delete_flag AS deleteFlag, " +
            "create_time AS createTime " +
            "FROM jsh_combo WHERE id = #{id} AND tenant_id = #{tenantId} " +
            "AND IFNULL(delete_flag, '0') = '0'")
    Combo selectCombo(@Param("id") Long id, @Param("tenantId") Long tenantId);

    @Select({"<script>",
            "SELECT c.id, c.name, c.enabled, c.create_time AS createTime,",
            "(SELECT COUNT(*) FROM jsh_combo_group g WHERE g.combo_id = c.id AND IFNULL(g.delete_flag, '0') = '0') AS groupCount,",
            "(SELECT COUNT(*) FROM jsh_combo_sku s WHERE s.combo_id = c.id AND IFNULL(s.delete_flag, '0') = '0') AS skuCount",
            "FROM jsh_combo c",
            "WHERE c.tenant_id = #{tenantId} AND IFNULL(c.delete_flag, '0') = '0'",
            "<if test='name != null and name != \"\"'>",
            "AND c.name LIKE CONCAT('%', #{name}, '%')",
            "</if>",
            "ORDER BY c.id DESC",
            "</script>"})
    List<Map<String, Object>> selectComboList(@Param("tenantId") Long tenantId, @Param("name") String name);

    @Insert("INSERT INTO jsh_combo_group (combo_id, name, show_image, sort_no, tenant_id, delete_flag) " +
            "VALUES (#{comboId}, #{name}, #{showImage}, #{sortNo}, #{tenantId}, '0')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertGroup(ComboGroup group);

    @Update("UPDATE jsh_combo_group SET delete_flag = '1' " +
            "WHERE combo_id = #{comboId} AND tenant_id = #{tenantId}")
    int deleteGroupsByComboId(@Param("comboId") Long comboId, @Param("tenantId") Long tenantId);

    @Select("SELECT id, combo_id AS comboId, name, show_image AS showImage, sort_no AS sortNo " +
            "FROM jsh_combo_group WHERE combo_id = #{comboId} AND tenant_id = #{tenantId} " +
            "AND IFNULL(delete_flag, '0') = '0' ORDER BY sort_no, id")
    List<ComboGroup> selectGroups(@Param("comboId") Long comboId, @Param("tenantId") Long tenantId);

    @Insert("INSERT INTO jsh_combo_group_item (combo_id, group_id, material_id, sku_id, qty, sort_no, tenant_id, delete_flag) " +
            "VALUES (#{comboId}, #{groupId}, #{materialId}, #{skuId}, #{qty}, #{sortNo}, #{tenantId}, '0')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertGroupItem(ComboGroupItem item);

    @Update("UPDATE jsh_combo_group_item SET delete_flag = '1' " +
            "WHERE combo_id = #{comboId} AND tenant_id = #{tenantId}")
    int deleteGroupItemsByComboId(@Param("comboId") Long comboId, @Param("tenantId") Long tenantId);

    @Select("SELECT gi.id, gi.material_id AS materialId, gi.sku_id AS skuId, gi.qty, " +
            "m.name, m.standard, m.unit, s.sku_code AS skuCode, s.spec_summary AS spec, " +
            "s.commodity_decimal AS price, " +
            "COALESCE((SELECT ss.image_url FROM sku_spec ss WHERE ss.sku_id = s.id " +
            "AND ss.image_url IS NOT NULL AND ss.image_url <> '' LIMIT 1), s.image_url) AS imgUrl, " +
            "COALESCE((SELECT SUM(cs.current_number) FROM jsh_material_current_stock cs " +
            "WHERE cs.material_id = gi.material_id AND cs.sku_id = gi.sku_id " +
            "AND IFNULL(cs.delete_flag, '0') <> '1'), 0) AS stock " +
            "FROM jsh_combo_group_item gi " +
            "LEFT JOIN jsh_material m ON m.id = gi.material_id AND IFNULL(m.delete_flag, '0') <> '1' " +
            "LEFT JOIN sku s ON s.id = gi.sku_id AND s.deleted_at IS NULL " +
            "WHERE gi.group_id = #{groupId} AND gi.tenant_id = #{tenantId} " +
            "AND IFNULL(gi.delete_flag, '0') = '0' ORDER BY gi.sort_no, gi.id")
    List<Map<String, Object>> selectGroupItems(@Param("groupId") Long groupId, @Param("tenantId") Long tenantId);

    @Insert("INSERT INTO jsh_combo_sku (combo_id, combo_key, sku_code, sku_name, spec_summary, price, head_image, sort_no, tenant_id, delete_flag) " +
            "VALUES (#{comboId}, #{comboKey}, #{skuCode}, #{skuName}, #{specSummary}, #{price}, #{headImage}, #{sortNo}, #{tenantId}, '0')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertSku(ComboSku sku);

    @Update("UPDATE jsh_combo_sku SET delete_flag = '1' " +
            "WHERE combo_id = #{comboId} AND tenant_id = #{tenantId}")
    int deleteSkusByComboId(@Param("comboId") Long comboId, @Param("tenantId") Long tenantId);

    @Select("SELECT id, combo_id AS comboId, combo_key AS comboKey, sku_code AS skuCode, " +
            "sku_name AS skuName, spec_summary AS specSummary, price, head_image AS headImage, sort_no AS sortNo " +
            "FROM jsh_combo_sku WHERE combo_id = #{comboId} AND tenant_id = #{tenantId} " +
            "AND IFNULL(delete_flag, '0') = '0' ORDER BY sort_no, id")
    List<ComboSku> selectSkus(@Param("comboId") Long comboId, @Param("tenantId") Long tenantId);

    @Insert("INSERT INTO jsh_combo_sku_item (combo_id, combo_sku_id, material_id, sku_id, qty, tenant_id, delete_flag) " +
            "VALUES (#{comboId}, #{comboSkuId}, #{materialId}, #{skuId}, #{qty}, #{tenantId}, '0')")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertSkuItem(ComboSkuItem item);

    @Update("UPDATE jsh_combo_sku_item SET delete_flag = '1' " +
            "WHERE combo_id = #{comboId} AND tenant_id = #{tenantId}")
    int deleteSkuItemsByComboId(@Param("comboId") Long comboId, @Param("tenantId") Long tenantId);

    @Select("SELECT material_id AS materialId, sku_id AS skuId, qty " +
            "FROM jsh_combo_sku_item WHERE combo_sku_id = #{comboSkuId} AND tenant_id = #{tenantId} " +
            "AND IFNULL(delete_flag, '0') = '0' ORDER BY id")
    List<Map<String, Object>> selectSkuItems(@Param("comboSkuId") Long comboSkuId, @Param("tenantId") Long tenantId);
}
