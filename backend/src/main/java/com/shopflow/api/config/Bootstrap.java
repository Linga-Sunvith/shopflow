package com.shopflow.api.config;
import com.shopflow.api.auth.*;
import com.shopflow.api.inventory.*;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
@Component
public class Bootstrap implements CommandLineRunner {
    private final AccountRepository accounts; private final ProductRepository products;private final PasswordEncoder passwords;
    @Value("${shopflow.bootstrap-email}") String email;
    @Value("${shopflow.bootstrap-password}") String password;
    @Value("${shopflow.demo}") boolean demo;
    public Bootstrap(AccountRepository a,ProductRepository p,PasswordEncoder e){accounts=a;products=p;passwords=e;}
    public void run(String...args){
        if(accounts.count()==0){
            if(email.isBlank()||password.length()<12||password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72) throw new IllegalStateException("Set BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD (12–72 UTF-8 bytes)");
            accounts.save(new Account(email.trim().toLowerCase(Locale.ROOT),"Store administrator",passwords.encode(password),Account.Role.ADMIN));
        }
        if(demo&&products.count()==0){
            seed("DAI-101","Amul Butter 100g","Dairy","66",8,25);
            seed("DAI-102","Toned Milk 500ml","Dairy","30",10,0);
            seed("BAK-103","Whole Wheat Bread","Bakery","45",8,15);
            seed("GRO-104","Basmati Rice 1kg","Grocery","120",10,50);
            seed("GRO-105","White Sugar 1kg","Grocery","55",8,0);
            seed("BEV-106","Cold Brew Coffee","Beverages","110",6,18);
        }
    }
    private void seed(String sku,String name,String cat,String p,int level,int stock){products.save(new Product(sku,name,cat,new BigDecimal(p),level,stock));}
}
