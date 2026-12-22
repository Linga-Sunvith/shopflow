package com.shopflow.api;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={
    "spring.datasource.url=${TEST_DB_URL:jdbc:h2:mem:shopflow;MODE=PostgreSQL;DB_CLOSE_DELAY=-1}",
    "spring.datasource.username=${TEST_DB_USER:sa}","spring.datasource.password=${TEST_DB_PASSWORD:}",
    "shopflow.jwt-secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
    "shopflow.bootstrap-email=admin@example.test","shopflow.bootstrap-password=TestPassword123!","shopflow.demo=false"})
@AutoConfigureMockMvc
class InventoryIntegrationTest {
    @Autowired MockMvc mvc; @Autowired ObjectMapper json;
    String login(String email,String password)throws Exception{
        var body=mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(java.util.Map.of("email",email,"password",password))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer "+json.readTree(body).get("token").asText();
    }
    @Test void authenticationAndRoleAuthorization()throws Exception{
        mvc.perform(get("/api/v1/products")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"admin@example.test\",\"password\":\"wrong\"}")).andExpect(status().isUnauthorized());
        String admin=login("admin@example.test","TestPassword123!");
        String email="staff-"+UUID.randomUUID()+"@example.test";
        mvc.perform(post("/api/v1/users").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(java.util.Map.of("email",email,"displayName","Staff","password","TestStaffPass123!","role","STAFF")))).andExpect(status().isCreated());
        String staff=login(email,"TestStaffPass123!");
        mvc.perform(get("/api/v1/products").header("Authorization",staff)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/users").header("Authorization",staff)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/dashboard").header("Authorization",staff)).andExpect(status().isForbidden());
    }
    @Test void adjustmentIsIdempotentAndRejectsNegativeStock()throws Exception{
        String admin=login("admin@example.test","TestPassword123!");
        String sku="SKU-"+UUID.randomUUID();
        var input=java.util.Map.of("sku",sku,"name","Test Rice","category","Grocery","price",100,"reorderLevel",5,"active",true);
        String body=mvc.perform(post("/api/v1/products").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(input)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.stockQuantity").value(0)).andReturn().getResponse().getContentAsString();
        String productId=json.readTree(body).get("id").asText();
        String operation=UUID.randomUUID().toString();
        var adjustment=java.util.Map.of("operationId",operation,"productId",productId,"delta",10,"kind","RESTOCK","reason","Test delivery");
        String request=json.writeValueAsString(adjustment);
        mvc.perform(post("/api/v1/inventory/adjustments").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(request))
            .andExpect(status().isOk()).andExpect(jsonPath("$.product.stockQuantity").value(10)).andExpect(jsonPath("$.replayed").value(false));
        mvc.perform(post("/api/v1/inventory/adjustments").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(request))
            .andExpect(status().isOk()).andExpect(jsonPath("$.product.stockQuantity").value(10)).andExpect(jsonPath("$.replayed").value(true));
        var sale=java.util.Map.of("operationId",UUID.randomUUID().toString(),"productId",productId,"delta",-11,"kind","SALE","reason","Test sale");
        mvc.perform(post("/api/v1/inventory/adjustments").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(sale)))
            .andExpect(status().isConflict());
        var reused=java.util.Map.of("operationId",operation,"productId",productId,"delta",11,"kind","RESTOCK","reason","Test delivery");
        mvc.perform(post("/api/v1/inventory/adjustments").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(reused)))
            .andExpect(status().isConflict());
    }

    @Test void concurrentSalesCannotOversell()throws Exception{
        String admin=login("admin@example.test","TestPassword123!");
        var product=java.util.Map.of("sku","LOCK-"+UUID.randomUUID(),"name","Concurrency test","category","Grocery","price",100,"reorderLevel",2,"active",true);
        String body=mvc.perform(post("/api/v1/products").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(product))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id=json.readTree(body).get("id").asText();
        var restock=java.util.Map.of("operationId",UUID.randomUUID().toString(),"productId",id,"delta",5,"kind","RESTOCK","reason","Initial delivery");
        mvc.perform(post("/api/v1/inventory/adjustments").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(restock))).andExpect(status().isOk());
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)){
            var start=new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.Callable<Integer> sale=()->{
                var input=java.util.Map.of("operationId",UUID.randomUUID().toString(),"productId",id,"delta",-4,"kind","SALE","reason","Concurrent sale");
                start.await();
                return mvc.perform(post("/api/v1/inventory/adjustments").header("Authorization",admin).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(input))).andReturn().getResponse().getStatus();
            };
            var one=pool.submit(sale);var two=pool.submit(sale);start.countDown();
            var statuses=java.util.List.of(one.get(15,java.util.concurrent.TimeUnit.SECONDS),two.get(15,java.util.concurrent.TimeUnit.SECONDS));
            org.junit.jupiter.api.Assertions.assertTrue(statuses.contains(200)&&statuses.contains(409),"Expected one accepted and one rejected sale: "+statuses);
        }
    }
}
