package com.eldercare.service;

import com.eldercare.common.AuthPrincipal;
import com.eldercare.common.BizException;
import com.eldercare.mapper.PortalMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 养老服务门户：找养老院、老年大学、养老保健品、入驻申请与养老咨询。 */
@Service
@RequiredArgsConstructor
public class PortalService {

    private final PortalMapper portalMapper;

    public Map<String, Object> institutions(String keyword, String city, String type, String category, String tag,
                                           Integer minPrice, Integer maxPrice, int size) {
        int limit = size <= 0 ? 60 : Math.min(size, 200);
        List<Map<String, Object>> list = portalMapper.selectInstitutions("approved", keyword, city, type, category, tag, minPrice, maxPrice, limit);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", list.size());
        result.put("list", list);
        result.put("cities", portalMapper.selectCities());
        return result;
    }

    public Map<String, Object> courses(String category, String keyword, int size) {
        int limit = size <= 0 ? 60 : Math.min(size, 200);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", portalMapper.countCourses());
        result.put("list", portalMapper.selectCourses(category, keyword, limit));
        return result;
    }

    public Map<String, Object> products(String category, String keyword, int size) {
        int limit = size <= 0 ? 60 : Math.min(size, 200);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", portalMapper.countProducts());
        result.put("list", portalMapper.selectProducts(category, keyword, limit));
        return result;
    }

    /** 门户首页概览：机构数、课程数、商品数、待审核申请数（仅社区管理员可见待审核数） */
    /** 机构详情（仅已审核上架的机构可见） */
    public Map<String, Object> institutionDetail(String id) {
        Map<String, Object> row = portalMapper.selectInstitutionDetail(id);
        if (row == null) throw new BizException(404, "机构不存在或已下架");
        return row;
    }

    /** 课程详情 */
    public Map<String, Object> courseDetail(String id) {
        Map<String, Object> row = portalMapper.selectCourseDetail(id);
        if (row == null) throw new BizException(404, "课程不存在");
        return row;
    }

    /** 商品详情 */
    public Map<String, Object> productDetail(String id) {
        Map<String, Object> row = portalMapper.selectProductDetail(id);
        if (row == null) throw new BizException(404, "商品不存在");
        return row;
    }

    public Map<String, Object> summary(boolean includePending) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("institutions", portalMapper.countInstitutions("approved"));
        result.put("courses", portalMapper.countCourses());
        result.put("products", portalMapper.countProducts());
        if (includePending) result.put("pendingApplications", portalMapper.countPendingApplications());
        return result;
    }

    /** 个人提交机构入驻申请 */
    @Transactional
    public Map<String, Object> applyInstitution(Map<String, Object> payload, AuthPrincipal actor) {
        String name = str(payload.get("name"));
        if (name.length() < 2) throw new BizException("请填写机构名称");
        String city = str(payload.get("city"));
        String district = str(payload.get("district"));
        if (city.isBlank() || district.isBlank()) throw new BizException("请填写所在城市与区县");
        String address = str(payload.get("address"));
        if (address.isBlank()) throw new BizException("请填写详细地址");
        String contactName = str(payload.get("contactName"));
        String contactPhone = str(payload.get("contactPhone"));
        if (contactPhone.isBlank()) throw new BizException("请填写联系电话");
        int beds = intOf(payload.get("beds"));
        int price = intOf(payload.get("priceMonth"));

        String id = "INS" + System.currentTimeMillis();
        portalMapper.insertInstitution(id, name, orDefault(str(payload.get("type")), "民办"),
                orDefault(str(payload.get("category")), "综合性养老机构"), city, district, address, beds, price,
                str(payload.get("tags")), str(payload.get("facilities")), str(payload.get("intro")),
                contactName, contactPhone, actor == null ? null : actor.userId());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("status", "pending");
        result.put("message", "入驻申请已提交，等待社区管理员审核；通过后会自动为你的账号发放养老机构账号。");
        return result;
    }

    /** 养老咨询：游客也可提交，登录后可在个人中心查看 */
    @Transactional
    public Map<String, Object> submitConsultation(Map<String, Object> payload, AuthPrincipal actor) {
        String content = str(payload.get("content"));
        if (content.length() < 5) throw new BizException("请填写咨询内容（至少 5 个字）");
        String contactName = str(payload.get("contactName"));
        if (contactName.isBlank()) throw new BizException("请填写称呼");
        String contactPhone = str(payload.get("contactPhone"));
        if (contactPhone.isBlank()) throw new BizException("请填写联系电话");
        String id = "CS" + System.currentTimeMillis();
        portalMapper.insertConsultation(id, actor == null ? null : actor.userId(), contactName, contactPhone,
                orDefault(str(payload.get("topic")), "养老咨询"), content);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("message", "咨询已提交，工作人员会尽快联系你。");
        return result;
    }

    /** 购买养老保健品 */
    @Transactional
    public Map<String, Object> purchase(Map<String, Object> payload, AuthPrincipal actor) {
        String productId = str(payload.get("productId"));
        if (productId.isBlank()) throw new BizException("请选择商品");
        int quantity = Math.max(1, intOf(payload.get("quantity")));
        Integer stock = portalMapper.selectStock(productId);
        if (stock == null) throw new BizException(404, "商品不存在");
        if (stock < quantity) throw new BizException("库存不足，当前剩余 " + stock);
        int price = intOf(payload.get("price"));
        int amount = price * quantity;
        if (portalMapper.decreaseStock(productId, quantity) == 0) throw new BizException("库存不足，购买失败");
        String id = "PU" + System.currentTimeMillis();
        portalMapper.insertPurchase(id, actor.userId(), productId, quantity, amount);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("amount", amount);
        result.put("message", "下单成功，请在个人中心查看订单。");
        return result;
    }

    /** 机构账号查看本机构档案 */
    public Map<String, Object> institutionProfile(String institutionId) {
        List<Map<String, Object>> list = portalMapper.selectInstitutions("approved", null, null, null, null, null, null, null, 500);
        return list.stream()
                .filter(row -> institutionId.equals(String.valueOf(row.get("id"))))
                .findFirst()
                .orElseThrow(() -> new BizException(404, "机构档案不存在"));
    }

    /** 机构账号维护本机构资料 */
    public void updateInstitutionProfile(String institutionId, Map<String, Object> payload) {
        portalMapper.updateInstitution(institutionId,
                str(payload.get("name")), str(payload.get("type")), str(payload.get("category")),
                str(payload.get("city")), str(payload.get("district")), str(payload.get("address")),
                intOf(payload.get("beds")), intOf(payload.get("priceMonth")),
                str(payload.get("tags")), str(payload.get("facilities")), str(payload.get("intro")),
                str(payload.get("contactName")), str(payload.get("contactPhone")));
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }

    private String orDefault(String v, String fallback) {
        return v == null || v.isBlank() ? fallback : v;
    }

    private int intOf(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(v).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
