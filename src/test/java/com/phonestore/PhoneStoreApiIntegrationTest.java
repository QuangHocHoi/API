package com.phonestore;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PhoneStoreApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullEndToEndWorkflowAcrossAll37Endpoints() throws Exception {
        // 1. Admin login (seeded by DataInitializer)
        String adminToken = loginAndGetToken("admin", "123456");

        // Wrong password returns 401
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "admin", "password", "wrongpass"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. Category & Brand CRUD + Conflict checks
        MvcResult catRes = mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Smartphone", "description", "Điện thoại thông minh"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Smartphone"))
                .andReturn();
        long categoryId = readJson(catRes).get("id").asLong();

        // Duplicate category -> 409
        mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Smartphone", "description", "Dup"))))
                .andExpect(status().isConflict());

        // Update category
        mockMvc.perform(put("/api/categories/" + categoryId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Smartphone Cao Cấp", "description", "Flagship"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Smartphone Cao Cấp"));

        // Public list categories
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        // Create Brand
        MvcResult brandRes = mockMvc.perform(post("/api/brands")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Apple", "logo", "apple.png"))))
                .andExpect(status().isCreated())
                .andReturn();
        long brandId = readJson(brandRes).get("id").asLong();

        mockMvc.perform(put("/api/brands/" + brandId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Apple Inc", "logo", "apple-new.png"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.logo").value("apple-new.png"));

        mockMvc.perform(get("/api/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Apple Inc"));

        // 3. Products CRUD + Filter + Search + Soft Delete
        MvcResult prod1Res = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", "iPhone 15 128GB",
                                "price", 19990000,
                                "stock", 10,
                                "description", "Chip A16 Bionic",
                                "image", "iphone15.jpg",
                                "specs", "RAM 6GB, 128GB, Đen",
                                "categoryId", categoryId,
                                "brandId", brandId,
                                "status", "DANG_BAN"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category.name").value("Smartphone Cao Cấp"))
                .andExpect(jsonPath("$.brand.name").value("Apple Inc"))
                .andReturn();
        long product1Id = readJson(prod1Res).get("id").asLong();

        MvcResult prod2Res = mockMvc.perform(post("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", "iPhone 14 Pro",
                                "price", 15000000,
                                "stock", 5,
                                "description", "A16",
                                "image", "iphone14pro.jpg",
                                "specs", "RAM 6GB, 128GB",
                                "categoryId", categoryId,
                                "brandId", brandId
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long product2Id = readJson(prod2Res).get("id").asLong();

        // Update product 2 & soft delete product 2
        mockMvc.perform(put("/api/products/" + product2Id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", "iPhone 14 Pro Updated",
                                "price", 15500000,
                                "stock", 6,
                                "description", "A16 Updated",
                                "image", "iphone14pro.jpg",
                                "specs", "RAM 6GB, 128GB",
                                "categoryId", categoryId,
                                "brandId", brandId,
                                "status", "DANG_BAN"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(15500000));

        mockMvc.perform(delete("/api/products/" + product2Id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Đã ngừng bán sản phẩm"));

        // Blocking category/brand delete while products exist -> 409
        mockMvc.perform(delete("/api/categories/" + categoryId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/brands/" + brandId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Public product listing only sees DANG_BAN; Admin sees NGUNG_BAN with status=NGUNG_BAN
        mockMvc.perform(get("/api/products")
                        .param("categoryId", String.valueOf(categoryId))
                        .param("brandId", String.valueOf(brandId))
                        .param("minPrice", "10000000")
                        .param("maxPrice", "25000000")
                        .param("sort", "price,asc")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(product1Id))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/products")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "ALL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        // Search by brand or product name
        mockMvc.perform(get("/api/products/search").param("keyword", "apple"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        mockMvc.perform(get("/api/products/" + product1Id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("iPhone 15 128GB"));

        // 4. Customer registration, profile & password change
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "username", "nguyenvana",
                                "password", "123456",
                                "email", "vana@gmail.com",
                                "fullName", "Nguyễn Văn A",
                                "phone", "0912345678",
                                "address", "Cầu Giấy, Hà Nội"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andReturn();
        assertTrue(readJson(regRes).get("accountId").asLong() > 0);

        // Duplicate register -> 409
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "username", "nguyenvana",
                                "password", "123456",
                                "email", "other@gmail.com",
                                "fullName", "Nguyễn Văn A",
                                "phone", "0912345678"
                        ))))
                .andExpect(status().isConflict());

        // Second customer for cross-user 403 tests
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "username", "tranthib",
                                "password", "123456",
                                "email", "thib@gmail.com",
                                "fullName", "Trần Thị B",
                                "phone", "0987654321",
                                "address", "Đống Đa, Hà Nội"
                        ))))
                .andExpect(status().isCreated());

        String cust1Token = loginAndGetToken("nguyenvana", "123456");
        String cust2Token = loginAndGetToken("tranthib", "123456");

        // /api/auth/me & /api/customers/me
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("nguyenvana"))
                .andExpect(jsonPath("$.status").value("HOAT_DONG"));

        MvcResult meProfileRes = mockMvc.perform(get("/api/customers/me")
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nguyễn Văn A"))
                .andReturn();
        long cust1Id = readJson(meProfileRes).get("id").asLong();

        mockMvc.perform(put("/api/customers/me")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Nguyễn Văn A Updated",
                                "phone", "0912345679",
                                "address", "Thanh Xuân, Hà Nội"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nguyễn Văn A Updated"));

        // Change password
        mockMvc.perform(put("/api/auth/change-password")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("oldPassword", "wrong", "newPassword", "654321"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/auth/change-password")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("oldPassword", "123456", "newPassword", "654321"))))
                .andExpect(status().isOk());

        cust1Token = loginAndGetToken("nguyenvana", "654321");

        // 5. Cart operations
        mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.totalAmount").value(0));

        // Add NGUNG_BAN product -> 400
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", product2Id, "quantity", 1))))
                .andExpect(status().isBadRequest());

        // Add product 1 (qty 1) then merge (qty 1 => 2)
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", product1Id, "quantity", 1))))
                .andExpect(status().isOk());

        MvcResult cartAddRes = mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", product1Id, "quantity", 1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(2))
                .andExpect(jsonPath("$.totalAmount").value(39980000))
                .andReturn();
        long cartItemId = readJson(cartAddRes).get("items").get(0).get("itemId").asLong();

        // Update cart item qty to 3, then exceed stock (11 -> 400), then delete item & clear cart
        mockMvc.perform(put("/api/cart/items/" + cartItemId)
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("quantity", 3))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(3));

        mockMvc.perform(put("/api/cart/items/" + cartItemId)
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("quantity", 11))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(delete("/api/cart/items/" + cartItemId)
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", product1Id, "quantity", 2))))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/cart").header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isOk());

        // 6. Order placement + Customer cancel (stock restored)
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", product1Id, "quantity", 2))))
                .andExpect(status().isOk());

        MvcResult order1Res = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "receiverName", "Nguyễn Văn A",
                                "receiverPhone", "0912345678",
                                "shippingAddress", "Cầu Giấy, Hà Nội",
                                "paymentMethod", "COD",
                                "note", "Giao giờ hành chính"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CHO_XAC_NHAN"))
                .andExpect(jsonPath("$.totalAmount").value(39980000))
                .andReturn();
        long order1Id = readJson(order1Res).get("id").asLong();

        // Stock dropped from 10 to 8, cart is empty
        mockMvc.perform(get("/api/products/" + product1Id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(8));
        mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        // Customer 2 cannot read/cancel Customer 1's order -> 403
        mockMvc.perform(get("/api/orders/" + order1Id).header("Authorization", "Bearer " + cust2Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/orders/" + order1Id + "/history").header("Authorization", "Bearer " + cust2Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/orders/" + order1Id + "/cancel").header("Authorization", "Bearer " + cust2Token))
                .andExpect(status().isForbidden());

        // Customer 1 cancels order 1 -> stock restored to 10
        mockMvc.perform(patch("/api/orders/" + order1Id + "/cancel")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("note", "Đặt nhầm sản phẩm"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HUY"));

        mockMvc.perform(get("/api/products/" + product1Id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(10));

        // 7. Order 2 -> Full Admin workflow to HOAN_THANH
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("productId", product1Id, "quantity", 3))))
                .andExpect(status().isOk());

        MvcResult order2Res = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "receiverName", "Nguyễn Văn A",
                                "receiverPhone", "0912345678",
                                "shippingAddress", "Cầu Giấy, Hà Nội",
                                "paymentMethod", "COD",
                                "note", "Đơn 2"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long order2Id = readJson(order2Res).get("id").asLong();

        mockMvc.perform(get("/api/orders/my-orders")
                        .header("Authorization", "Bearer " + cust1Token)
                        .param("status", "CHO_XAC_NHAN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/orders")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        // Admin confirms -> Customer cancel now rejected (400)
        mockMvc.perform(patch("/api/orders/" + order2Id + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "DA_XAC_NHAN", "note", "Đã gọi xác nhận"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DA_XAC_NHAN"));

        mockMvc.perform(patch("/api/orders/" + order2Id + "/cancel")
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isBadRequest());

        // Admin ships -> Admin cancel now rejected (400)
        mockMvc.perform(patch("/api/orders/" + order2Id + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "DANG_GIAO", "note", "Đang giao"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/orders/" + order2Id + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "HUY"))))
                .andExpect(status().isBadRequest());

        // Admin completes
        mockMvc.perform(patch("/api/orders/" + order2Id + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "HOAN_THANH", "note", "Đã thu tiền COD"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HOAN_THANH"));

        mockMvc.perform(get("/api/orders/" + order2Id + "/history")
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].oldStatus").value(nullValue()))
                .andExpect(jsonPath("$[3].newStatus").value("HOAN_THANH"));

        // 8. Admin customer management & account locking
        mockMvc.perform(get("/api/customers")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("keyword", "vana"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));

        mockMvc.perform(get("/api/customers/" + cust1Id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("nguyenvana"));

        mockMvc.perform(put("/api/customers/" + cust1Id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "fullName", "Nguyễn Văn A Admin Edited",
                                "phone", "0912345670",
                                "address", "Hai Bà Trưng, Hà Nội"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nguyễn Văn A Admin Edited"));

        // Lock customer -> existing JWT & new login return 403
        mockMvc.perform(patch("/api/customers/" + cust1Id + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "BI_KHOA"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BI_KHOA"));

        mockMvc.perform(get("/api/customers/me")
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", "nguyenvana", "password", "654321"))))
                .andExpect(status().isForbidden());

        // Unlock restores access
        mockMvc.perform(patch("/api/customers/" + cust1Id + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "HOAT_DONG"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/customers/me")
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isOk());

        // 9. Statistics (only HOAN_THANH order 2 counts: 3 * 19,990,000 = 59,970,000)
        String today = LocalDate.now().toString();
        String thisMonth = YearMonth.now().toString();

        mockMvc.perform(get("/api/statistics/revenue")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("type", "day")
                        .param("from", today)
                        .param("to", today))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(59970000))
                .andExpect(jsonPath("$.totalOrders").value(1))
                .andExpect(jsonPath("$.topProducts[0].productId").value(product1Id))
                .andExpect(jsonPath("$.topProducts[0].quantitySold").value(3));

        mockMvc.perform(get("/api/statistics/revenue")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("type", "month")
                        .param("from", thisMonth)
                        .param("to", thisMonth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(59970000));

        // Customer calling admin endpoint -> 403; unauthenticated -> 401
        mockMvc.perform(get("/api/statistics/revenue")
                        .header("Authorization", "Bearer " + cust1Token)
                        .param("type", "day")
                        .param("from", today)
                        .param("to", today))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isUnauthorized());
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return readJson(result).get("token").asText();
    }

    private String json(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}
