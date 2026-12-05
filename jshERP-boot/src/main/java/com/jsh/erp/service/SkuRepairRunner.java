package com.jsh.erp.service;

import com.jsh.erp.datasource.entities.SkuSpec;
import com.jsh.erp.utils.SkuSpecUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 * 存量 SKU 规格数据一次性修复命令
 *
 * 通过配置开关触发（默认关闭）：
 *   sku.repair.mode=audit  只读统计不一致数量
 *   sku.repair.mode=apply  以 sku_spec（套餐以 jsh_combo_sku）为准重算冗余字段
 *
 * 使用原生 JDBC 执行：启动阶段没有 HTTP 请求上下文，MyBatis 多租户拦截器无法解析 token，
 * 这里直接按行内 tenant_id 处理，避免依赖请求线程。
 */
@Component
public class SkuRepairRunner implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(SkuRepairRunner.class);

    @Value("${sku.repair.mode:off}")
    private String mode;

    @Resource
    private DataSource dataSource;

    @Override
    public void run(ApplicationArguments args) {
        String effectiveMode = mode == null ? "off" : mode.trim();
        boolean fromFlagTable = false;
        try (Connection conn = dataSource.getConnection()) {
            String flag = queryString(conn, "SELECT mode FROM sku_repair_flag WHERE mode IN ('audit','apply') LIMIT 1");
            if (flag != null && !flag.trim().isEmpty()) {
                effectiveMode = flag.trim();
                fromFlagTable = true;
            }
        } catch (Exception ignore) {
            // 标志表不存在时按配置开关处理
        }
        if (effectiveMode.isEmpty() || "off".equalsIgnoreCase(effectiveMode)) {
            return;
        }
        try {
            printAudit();
            if ("apply".equalsIgnoreCase(effectiveMode)) {
                applyNormalSku();
                applyComboSku();
                printAudit();
            }
            if (fromFlagTable) {
                clearFlag();
            }
        } catch (Exception e) {
            logger.error("SKU规格存量修复失败", e);
        }
    }

    private void clearFlag() {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM sku_repair_flag")) {
            ps.executeUpdate();
        } catch (Exception e) {
            logger.warn("清理SKU修复标志失败：{}", e.getMessage());
        }
    }

    private String queryString(Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    private void printAudit() {
        try (Connection conn = dataSource.getConnection()) {
            int mismatch = queryInt(conn, "SELECT COUNT(*) FROM sku s WHERE s.deleted_at IS NULL " +
                    "AND EXISTS (SELECT 1 FROM sku_spec ss WHERE ss.sku_id = s.id) " +
                    "AND JSON_LENGTH(s.spec_json) <> (SELECT COUNT(*) FROM sku_spec ss WHERE ss.sku_id = s.id)");
            int question = queryInt(conn, "SELECT COUNT(*) FROM sku WHERE deleted_at IS NULL AND spec_json LIKE '%?%'");
            int comboMissing = queryInt(conn, "SELECT COUNT(*) FROM jsh_combo_sku c JOIN sku s ON s.id = c.sku_id " +
                    "WHERE IFNULL(c.delete_flag,'0')='0' AND s.deleted_at IS NULL " +
                    "AND NOT EXISTS (SELECT 1 FROM sku_spec ss WHERE ss.sku_id = c.sku_id)");
            logger.info("SKU规格审计：普通SKU冗余不一致={}，含问号={}，套餐SKU缺规格事实={}", mismatch, question, comboMissing);
        } catch (Exception e) {
            logger.error("SKU规格审计失败", e);
        }
    }

    private void applyNormalSku() {
        String listSql = "SELECT id FROM sku s WHERE s.deleted_at IS NULL " +
                "AND EXISTS (SELECT 1 FROM sku_spec ss WHERE ss.sku_id = s.id)";
        int fixed = 0;
        int failed = 0;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement listPs = conn.prepareStatement(listSql);
             ResultSet rs = listPs.executeQuery()) {
            while (rs.next()) {
                Long skuId = rs.getLong("id");
                try {
                    if (rebuildNormalSku(conn, skuId)) {
                        fixed++;
                    }
                } catch (Exception e) {
                    failed++;
                    logger.error("重建普通SKU规格失败 skuId={}", skuId, e);
                }
            }
        } catch (Exception e) {
            logger.error("遍历普通SKU失败", e);
            return;
        }
        logger.info("普通SKU规格重建完成：成功={}，失败={}", fixed, failed);
    }

    private boolean rebuildNormalSku(Connection conn, Long skuId) throws Exception {
        List<SkuSpec> specs = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT spec_value, image_url FROM sku_spec WHERE sku_id = ? ORDER BY sort_no, id")) {
            ps.setLong(1, skuId);
            try (ResultSet rs = ps.executeQuery()) {
                int sortNo = 1;
                while (rs.next()) {
                    SkuSpec spec = new SkuSpec();
                    spec.setSpecValue(rs.getString("spec_value"));
                    spec.setImageUrl(rs.getString("image_url"));
                    spec.setSortNo(sortNo++);
                    specs.add(spec);
                }
            }
        }
        if (specs.isEmpty()) {
            return false;
        }
        String skuName = SkuSpecUtils.buildSkuName(specs);
        String specJson = SkuSpecUtils.buildSpecJson(specs, false);
        String specSummary = SkuSpecUtils.buildSpecSummary(specs);
        return updateSkuRedundant(conn, skuId, skuName, specJson, specSummary);
    }

    private void applyComboSku() {
        String listSql = "SELECT c.sku_id, c.sku_name, c.spec_summary, s.tenant_id " +
                "FROM jsh_combo_sku c JOIN sku s ON s.id = c.sku_id " +
                "WHERE IFNULL(c.delete_flag,'0')='0' AND s.deleted_at IS NULL";
        int fixed = 0;
        int failed = 0;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement listPs = conn.prepareStatement(listSql);
             ResultSet rs = listPs.executeQuery()) {
            while (rs.next()) {
                Long skuId = rs.getLong("sku_id");
                String skuName = rs.getString("sku_name");
                String specSummary = rs.getString("spec_summary");
                Long tenantId = rs.getObject("tenant_id") == null ? null : rs.getLong("tenant_id");
                try {
                    if (rebuildComboSku(conn, skuId, skuName, specSummary, tenantId)) {
                        fixed++;
                    }
                } catch (Exception e) {
                    failed++;
                    logger.error("重建套餐SKU规格失败 skuId={}", skuId, e);
                }
            }
        } catch (Exception e) {
            logger.error("遍历套餐SKU失败", e);
            return;
        }
        logger.info("套餐SKU规格重建完成：成功={}，失败={}", fixed, failed);
    }

    private boolean rebuildComboSku(Connection conn, Long skuId, String skuName, String specSummary, Long tenantId)
            throws Exception {
        List<SkuSpec> specs = new ArrayList<>();
        if (specSummary != null && !specSummary.trim().isEmpty()) {
            String[] parts = specSummary.split(";");
            int sortNo = 1;
            for (String part : parts) {
                if (part == null || part.trim().isEmpty()) {
                    continue;
                }
                SkuSpec spec = new SkuSpec();
                spec.setSpecValue(part.trim());
                spec.setSortNo(sortNo++);
                specs.add(spec);
            }
        }
        conn.setAutoCommit(false);
        try {
            try (PreparedStatement del = conn.prepareStatement("DELETE FROM sku_spec WHERE sku_id = ?")) {
                del.setLong(1, skuId);
                del.executeUpdate();
            }
            try (PreparedStatement ins = conn.prepareStatement(
                    "INSERT INTO sku_spec (sku_id, spec_name, spec_value, image_url, sort_no, tenant_id) " +
                            "VALUES (?, '', ?, NULL, ?, ?)")) {
                for (SkuSpec spec : specs) {
                    ins.setLong(1, skuId);
                    ins.setString(2, spec.getSpecValue());
                    ins.setInt(3, spec.getSortNo());
                    if (tenantId == null) {
                        ins.setNull(4, java.sql.Types.BIGINT);
                    } else {
                        ins.setLong(4, tenantId);
                    }
                    ins.addBatch();
                }
                ins.executeBatch();
            }
            String specJson = SkuSpecUtils.buildSpecJson(specs, true);
            String name = skuName == null || skuName.trim().isEmpty() ? SkuSpecUtils.buildSkuName(specs) : skuName.trim();
            boolean updated = updateSkuRedundant(conn, skuId, name, specJson,
                    specSummary == null ? "" : specSummary);
            conn.commit();
            return updated;
        } catch (Exception e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    /**
     * 按版本号更新冗余字段；版本冲突时重读一次再试
     */
    private boolean updateSkuRedundant(Connection conn, Long skuId, String skuName, String specJson,
                                       String specSummary) throws Exception {
        for (int attempt = 0; attempt < 2; attempt++) {
            Integer version = null;
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT version FROM sku WHERE id = ? AND deleted_at IS NULL")) {
                ps.setLong(1, skuId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        version = rs.getInt(1);
                    }
                }
            }
            if (version == null) {
                return false;
            }
            try (PreparedStatement up = conn.prepareStatement(
                    "UPDATE sku SET sku_name = ?, spec_json = ?, spec_summary = ?, version = version + 1 " +
                            "WHERE id = ? AND version = ? AND deleted_at IS NULL")) {
                up.setString(1, skuName);
                up.setString(2, specJson);
                up.setString(3, specSummary);
                up.setLong(4, skuId);
                up.setInt(5, version);
                if (up.executeUpdate() > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private int queryInt(Connection conn, String sql) throws Exception {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
