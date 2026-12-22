package com.shopflow.api.inventory;
import com.shopflow.api.auth.Account;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="stock_movements")
public class Movement {
    public enum Kind { SALE, RESTOCK, CORRECTION }
    @Id private UUID operationId;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id") private Product product;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="actor_id") private Account actor;
    private int delta;
    @Enumerated(EnumType.STRING) private Kind kind;
    @Column(nullable=false,length=240) private String reason;
    private int quantityAfter;
    private Instant createdAt;
    protected Movement(){}
    public Movement(UUID id,Product product,Account actor,int delta,Kind kind,String reason){
        operationId=id;this.product=product;this.actor=actor;this.delta=delta;this.kind=kind;this.reason=reason;
        this.quantityAfter=product.getStockQuantity();this.createdAt=Instant.now();
    }
    public UUID getOperationId(){return operationId;} public Product getProduct(){return product;} public Account getActor(){return actor;}
    public int getDelta(){return delta;} public Kind getKind(){return kind;} public String getReason(){return reason;}
    public int getQuantityAfter(){return quantityAfter;} public Instant getCreatedAt(){return createdAt;}
}
