package com.shopflow.api.inventory;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="products")
public class Product {
    @Id private UUID id;
    @Column(nullable=false,unique=true,length=50) private String sku;
    @Column(nullable=false,length=120) private String name;
    @Column(nullable=false,length=60) private String category;
    @Column(nullable=false,precision=12,scale=2) private BigDecimal price;
    private int stockQuantity;
    private int reorderLevel;
    private boolean active;
    @Version private long version;
    @Column(nullable=false) private Instant updatedAt;
    protected Product(){}
    public Product(String sku,String name,String category,BigDecimal price,int reorderLevel,int initial){
        this.id=UUID.randomUUID(); this.stockQuantity=initial; this.active=true;
        update(sku,name,category,price,reorderLevel,true);
    }
    public void update(String sku,String name,String category,BigDecimal price,int reorderLevel,boolean active){
        this.sku=sku; this.name=name; this.category=category; this.price=price; this.reorderLevel=reorderLevel; this.active=active; this.updatedAt=Instant.now();
    }
    public void adjust(int delta){stockQuantity=Math.addExact(stockQuantity,delta);updatedAt=Instant.now();}
    public UUID getId(){return id;} public String getSku(){return sku;} public String getName(){return name;}
    public String getCategory(){return category;} public BigDecimal getPrice(){return price;} public int getStockQuantity(){return stockQuantity;}
    public int getReorderLevel(){return reorderLevel;} public boolean isActive(){return active;} public long getVersion(){return version;}
    public Instant getUpdatedAt(){return updatedAt;}
}
