package com.eldercare.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface PortalMapper {

    // ---------------- 养老机构 ----------------
    @Select("<script>SELECT i.id, i.name, i.type, i.category, i.city, i.district, i.address, i.beds, i.price_month AS priceMonth, " +
            "i.tags, i.facilities, i.intro, i.contact_name AS contactName, i.contact_phone AS contactPhone, i.status, " +
            "DATE_FORMAT(i.created_at,'%Y-%m-%d') AS createdAt " +
            "FROM institution i " +
            "<where>" +
            "<if test='status != null and status != \"\"'> AND i.status = #{status}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND (i.name LIKE CONCAT('%',#{keyword},'%') OR i.intro LIKE CONCAT('%',#{keyword},'%') OR i.tags LIKE CONCAT('%',#{keyword},'%'))</if>" +
            "<if test='city != null and city != \"\"'> AND i.city = #{city}</if>" +
            "<if test='type != null and type != \"\"'> AND i.type = #{type}</if>" +
            "<if test='category != null and category != \"\"'> AND i.category = #{category}</if>" +
            "<if test='tag != null and tag != \"\"'> AND i.tags LIKE CONCAT('%',#{tag},'%')</if>" +
            "<if test='minPrice != null'> AND i.price_month &gt;= #{minPrice}</if>" +
            "<if test='maxPrice != null'> AND i.price_month &lt;= #{maxPrice}</if>" +
            "</where> ORDER BY i.price_month ASC, i.beds DESC LIMIT #{size}</script>")
    List<Map<String, Object>> selectInstitutions(@Param("status") String status,
                                                  @Param("keyword") String keyword,
                                                  @Param("city") String city,
                                                  @Param("type") String type,
                                                  @Param("category") String category,
                                                  @Param("tag") String tag,
                                                  @Param("minPrice") Integer minPrice,
                                                  @Param("maxPrice") Integer maxPrice,
                                                  @Param("size") int size);

    @Select("SELECT COUNT(*) FROM institution WHERE (#{status} IS NULL OR #{status} = '' OR status = #{status})")
    int countInstitutions(@Param("status") String status);

    @Select("SELECT DISTINCT city FROM institution WHERE status = 'approved' ORDER BY city")
    List<String> selectCities();

    @Select("SELECT id FROM institution WHERE id = #{id}")
    String selectInstitutionId(@Param("id") String id);

    @Select("SELECT id, name, type, category, city, district, address, beds, price_month AS priceMonth, " +
            "tags, facilities, intro, contact_name AS contactName, contact_phone AS contactPhone, " +
            "DATE_FORMAT(created_at,'%Y-%m-%d') AS createdAt FROM institution " +
            "WHERE id = #{id} AND status = 'approved'")
    Map<String, Object> selectInstitutionDetail(@Param("id") String id);

    @Select("SELECT id, name, category, teacher, schedule, place, capacity, enrolled, price, intro " +
            "FROM elder_course WHERE id = #{id}")
    Map<String, Object> selectCourseDetail(@Param("id") String id);

    @Select("SELECT id, name, category, brand, price, unit, stock, sales, intro FROM health_product WHERE id = #{id}")
    Map<String, Object> selectProductDetail(@Param("id") String id);

    @Select("SELECT applicant_id FROM institution WHERE id = #{id}")
    String selectApplicant(@Param("id") String id);

    @Select("SELECT account_id FROM institution WHERE id = #{id}")
    String selectAccount(@Param("id") String id);

    @Insert("INSERT INTO institution (id, name, type, category, city, district, address, beds, price_month, tags, facilities, intro, " +
            "contact_name, contact_phone, status, applicant_id, created_at) " +
            "VALUES (#{id}, #{name}, #{type}, #{category}, #{city}, #{district}, #{address}, #{beds}, #{priceMonth}, #{tags}, #{facilities}, #{intro}, " +
            "#{contactName}, #{contactPhone}, 'pending', #{applicantId}, NOW())")
    int insertInstitution(@Param("id") String id, @Param("name") String name, @Param("type") String type,
                          @Param("category") String category, @Param("city") String city, @Param("district") String district,
                          @Param("address") String address, @Param("beds") int beds, @Param("priceMonth") int priceMonth,
                          @Param("tags") String tags, @Param("facilities") String facilities, @Param("intro") String intro,
                          @Param("contactName") String contactName, @Param("contactPhone") String contactPhone,
                          @Param("applicantId") String applicantId);

    @Update("UPDATE institution SET status = #{status}, review_note = #{note}, reviewed_by = #{reviewer}, reviewed_at = NOW(), " +
            "account_id = #{accountId} WHERE id = #{id} AND status = 'pending'")
    int reviewInstitution(@Param("id") String id, @Param("status") String status, @Param("note") String note,
                          @Param("reviewer") String reviewer, @Param("accountId") String accountId);

    @Update("UPDATE institution SET name=#{name}, type=#{type}, category=#{category}, city=#{city}, district=#{district}, " +
            "address=#{address}, beds=#{beds}, price_month=#{priceMonth}, tags=#{tags}, facilities=#{facilities}, intro=#{intro}, " +
            "contact_name=#{contactName}, contact_phone=#{contactPhone} WHERE id=#{id}")
    int updateInstitution(@Param("id") String id, @Param("name") String name, @Param("type") String type,
                          @Param("category") String category, @Param("city") String city, @Param("district") String district,
                          @Param("address") String address, @Param("beds") int beds, @Param("priceMonth") int priceMonth,
                          @Param("tags") String tags, @Param("facilities") String facilities, @Param("intro") String intro,
                          @Param("contactName") String contactName, @Param("contactPhone") String contactPhone);

    // ---------------- 老年大学 ----------------
    @Select("<script>SELECT id, name, category, teacher, schedule, place, capacity, enrolled, price, intro " +
            "FROM elder_course " +
            "<where><if test='category != null and category != \"\"'> AND category = #{category}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND (name LIKE CONCAT('%',#{keyword},'%') OR teacher LIKE CONCAT('%',#{keyword},'%'))</if></where>" +
            " ORDER BY category, name LIMIT #{size}</script>")
    List<Map<String, Object>> selectCourses(@Param("category") String category,
                                            @Param("keyword") String keyword,
                                            @Param("size") int size);

    @Select("SELECT COUNT(*) FROM elder_course")
    int countCourses();

    // ---------------- 养老保健品 ----------------
    @Select("<script>SELECT id, name, category, brand, price, unit, stock, sales, intro FROM health_product " +
            "<where><if test='category != null and category != \"\"'> AND category = #{category}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND (name LIKE CONCAT('%',#{keyword},'%') OR brand LIKE CONCAT('%',#{keyword},'%'))</if></where>" +
            " ORDER BY sales DESC, price ASC LIMIT #{size}</script>")
    List<Map<String, Object>> selectProducts(@Param("category") String category,
                                             @Param("keyword") String keyword,
                                             @Param("size") int size);

    @Select("SELECT COUNT(*) FROM health_product")
    int countProducts();

    @Select("SELECT stock FROM health_product WHERE id = #{id}")
    Integer selectStock(@Param("id") String id);

    @Update("UPDATE health_product SET stock = stock - #{quantity}, sales = sales + #{quantity} WHERE id = #{id} AND stock >= #{quantity}")
    int decreaseStock(@Param("id") String id, @Param("quantity") int quantity);

    // ---------------- 咨询与购买 ----------------
    @Insert("INSERT INTO consultation (id, user_id, contact_name, contact_phone, topic, content, status, created_at) " +
            "VALUES (#{id}, #{userId}, #{contactName}, #{contactPhone}, #{topic}, #{content}, 'pending', NOW())")
    int insertConsultation(@Param("id") String id, @Param("userId") String userId, @Param("contactName") String contactName,
                           @Param("contactPhone") String contactPhone, @Param("topic") String topic,
                           @Param("content") String content);

    @Select("SELECT id, topic, content, status, reply, DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createdAt " +
            "FROM consultation WHERE user_id = #{userId} ORDER BY created_at DESC LIMIT #{size}")
    List<Map<String, Object>> selectConsultations(@Param("userId") String userId, @Param("size") int size);

    @Insert("INSERT INTO purchase (id, user_id, product_id, quantity, amount, status, created_at) " +
            "VALUES (#{id}, #{userId}, #{productId}, #{quantity}, #{amount}, 'paid', NOW())")
    int insertPurchase(@Param("id") String id, @Param("userId") String userId, @Param("productId") String productId,
                       @Param("quantity") int quantity, @Param("amount") int amount);

    @Select("SELECT p.id, p.quantity, p.amount, p.status, DATE_FORMAT(p.created_at,'%Y-%m-%d %H:%i') AS createdAt, " +
            "g.name AS productName, g.price AS unitPrice FROM purchase p JOIN health_product g ON g.id = p.product_id " +
            "WHERE p.user_id = #{userId} ORDER BY p.created_at DESC LIMIT #{size}")
    List<Map<String, Object>> selectPurchases(@Param("userId") String userId, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM purchase WHERE user_id = #{userId}")
    int countPurchases(@Param("userId") String userId);

    // ---------------- 社区管理员：入驻审核 ----------------
    @Select("<script>SELECT i.id, i.name, i.type, i.category, i.city, i.district, i.address, i.beds, i.price_month AS priceMonth, " +
            "i.tags, i.facilities, i.intro, i.contact_name AS contactName, i.contact_phone AS contactPhone, i.status, " +
            "u.username AS applicant, u.display_name AS applicantName, i.review_note AS reviewNote, " +
            "DATE_FORMAT(i.created_at,'%Y-%m-%d %H:%i') AS createdAt " +
            "FROM institution i LEFT JOIN sys_user u ON u.id = i.applicant_id " +
            "<where><if test='status != null and status != \"\"'> AND i.status = #{status}</if></where>" +
            " ORDER BY FIELD(i.status,'pending','approved','rejected'), i.created_at DESC LIMIT #{size}</script>")
    List<Map<String, Object>> selectApplications(@Param("status") String status, @Param("size") int size);

    @Select("SELECT id, name, type, category, city, district, status, review_note AS reviewNote, " +
            "DATE_FORMAT(created_at,'%Y-%m-%d %H:%i') AS createdAt, " +
            "DATE_FORMAT(reviewed_at,'%Y-%m-%d %H:%i') AS reviewedAt " +
            "FROM institution WHERE applicant_id = #{applicantId} ORDER BY created_at DESC")
    List<Map<String, Object>> selectInstitutionsByApplicant(@Param("applicantId") String applicantId);

    @Select("SELECT COUNT(*) FROM institution WHERE status = 'pending'")
    int countPendingApplications();
}
