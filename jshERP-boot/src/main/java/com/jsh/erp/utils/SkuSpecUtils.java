package com.jsh.erp.utils;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.jsh.erp.datasource.entities.SkuSpec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * SKU 规格冗余字段生成工具
 *
 * 三条硬性约定（交接文档红线）：
 * 1. spec_json / spec_summary 必须由后端生成，严禁前端传入
 * 2. 拼接顺序必须统一按 sort_no 排序，否则组合搜索会失效
 * 3. 格式固定：spec_summary = 红;L（仅规格值，英文分号，无空格）
 */
public class SkuSpecUtils {

    /** 摘要中规格项之间的分隔符 */
    public static final String SUMMARY_ITEM_SEPARATOR = ";";

    /** sku_name 中规格值之间的分隔符 */
    public static final String SKU_NAME_SEPARATOR = " ";

    private SkuSpecUtils() {
    }

    /**
     * 过滤空规格并按 sort_no 升序排序（sort_no 相同保持原顺序，稳定排序）
     */
    public static List<SkuSpec> sortBySortNo(List<SkuSpec> specs) {
        List<SkuSpec> list = new ArrayList<>();
        if (specs == null) {
            return list;
        }
        for (SkuSpec spec : specs) {
            if (spec == null) {
                continue;
            }
            if (isBlank(spec.getSpecValue())) {
                continue;
            }
            list.add(spec);
        }
        list.sort(Comparator.comparingInt(spec -> spec.getSortNo() == null ? 0 : spec.getSortNo()));
        return list;
    }

    /**
     * 生成前端渲染用 JSON：[{"specName":"颜色","value":"红"}]
     * specName 是规格维度的稳定标识，前端回填/编辑必须按它匹配，不能用数组下标
     */
    public static String buildSpecJson(List<SkuSpec> specs) {
        return buildSpecJson(specs, false);
    }

    /**
     * 生成前端渲染用 JSON
     *
     * @param combo 套餐 SKU 为 true，输出 {"combo":true,"value":"..."}，
     *              前端据此不对 "/" 组合规格做首段截断
     */
    public static String buildSpecJson(List<SkuSpec> specs, boolean combo) {
        JSONArray array = new JSONArray();
        for (SkuSpec spec : sortBySortNo(specs)) {
            JSONObject item = new JSONObject(true);
            if (combo) {
                item.put("combo", true);
            }
            if (spec.getSpecName() != null && !spec.getSpecName().trim().isEmpty()) {
                item.put("specName", spec.getSpecName().trim());
            }
            item.put("value", spec.getSpecValue().trim());
            if (spec.getImageUrl() != null && !spec.getImageUrl().trim().isEmpty()) {
                item.put("image", spec.getImageUrl().trim());
            }
            array.add(item);
        }
        return array.toJSONString();
    }

    /**
     * 生成搜索用摘要：红;L
     */
    public static String buildSpecSummary(List<SkuSpec> specs) {
        StringBuilder builder = new StringBuilder();
        for (SkuSpec spec : sortBySortNo(specs)) {
            if (builder.length() > 0) {
                builder.append(SUMMARY_ITEM_SEPARATOR);
            }
            builder.append(spec.getSpecValue().trim());
        }
        return builder.toString();
    }

    /**
     * 生成展示名：红 L（仅规格值，按 sort_no 顺序空格连接）
     */
    public static String buildSkuName(List<SkuSpec> specs) {
        StringBuilder builder = new StringBuilder();
        for (SkuSpec spec : sortBySortNo(specs)) {
            if (builder.length() > 0) {
                builder.append(SKU_NAME_SEPARATOR);
            }
            builder.append(spec.getSpecValue().trim());
        }
        return builder.toString();
    }

    /**
     * 生成展示名：优先使用调用方指定名称（套餐 SKU 保持前端长名称），否则按规格值拼接
     */
    public static String buildSkuName(List<SkuSpec> specs, String nameOverride) {
        if (nameOverride != null && !nameOverride.trim().isEmpty()) {
            return nameOverride.trim();
        }
        return buildSkuName(specs);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
