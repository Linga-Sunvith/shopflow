package com.shopflow.api.inventory;
import com.shopflow.api.auth.*;
import com.shopflow.api.common.ApiException;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class InventoryService {
    private final ProductRepository products; private final MovementRepository movements;private final AccountRepository accounts;
    public InventoryService(ProductRepository p,MovementRepository m,AccountRepository a){products=p;movements=m;accounts=a;}
    public record ProductView(UUID id,String sku,String name,String category,BigDecimal price,int stockQuantity,int reorderLevel,boolean active,long version,Instant updatedAt){}
    public record ProductInput(@NotBlank @Size(max=50) String sku,@NotBlank @Size(max=120) String name,@NotBlank @Size(max=60) String category,
        @NotNull @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal price,@Min(0) @Max(1000000) int reorderLevel,boolean active){}
    public record Adjustment(@NotNull UUID operationId,@NotNull UUID productId,@Min(-1000000) @Max(1000000) int delta,@NotNull Movement.Kind kind,@NotBlank @Size(max=240) String reason){}
    public record MovementView(UUID operationId,UUID productId,String productName,String sku,String actor,int delta,Movement.Kind kind,String reason,int quantityAfter,Instant createdAt){}
    public record AdjustmentResult(MovementView movement,ProductView product,boolean replayed){}
    public record Dashboard(long activeProducts,long totalUnits,long lowStock,BigDecimal inventoryValue,List<ProductView> lowStockProducts,List<MovementView> recentMovements){}
    static ProductView view(Product p){return new ProductView(p.getId(),p.getSku(),p.getName(),p.getCategory(),p.getPrice(),p.getStockQuantity(),p.getReorderLevel(),p.isActive(),p.getVersion(),p.getUpdatedAt());}
    static MovementView view(Movement m){return new MovementView(m.getOperationId(),m.getProduct().getId(),m.getProduct().getName(),m.getProduct().getSku(),m.getActor().getDisplayName(),m.getDelta(),m.getKind(),m.getReason(),m.getQuantityAfter(),m.getCreatedAt());}
    @Transactional(readOnly=true) public List<ProductView> list(){return products.findAll(Sort.by("name")).stream().map(InventoryService::view).toList();}
    @Transactional public ProductView create(ProductInput i){
        var p=new Product(i.sku().trim().toUpperCase(Locale.ROOT),i.name().trim(),i.category().trim(),i.price(),i.reorderLevel(),0);
        if(!i.active())p.update(p.getSku(),p.getName(),p.getCategory(),p.getPrice(),p.getReorderLevel(),false);
        return view(products.saveAndFlush(p));
    }
    private Product lock(UUID id){return products.lockById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Product not found"));}
    @Transactional public ProductView update(UUID id,ProductInput i){
        var p=lock(id);p.update(i.sku().trim().toUpperCase(Locale.ROOT),i.name().trim(),i.category().trim(),i.price(),i.reorderLevel(),i.active());
        products.flush();return view(p);
    }
    @Transactional public AdjustmentResult adjust(Adjustment a,UUID actorId){
        var p=lock(a.productId());
        var existing=movements.findById(a.operationId());
        if(existing.isPresent()){
            var m=existing.get();
            if(!m.getProduct().getId().equals(a.productId())||!m.getActor().getId().equals(actorId)||m.getDelta()!=a.delta()||m.getKind()!=a.kind()||!m.getReason().equals(a.reason().trim()))
                throw new ApiException(HttpStatus.CONFLICT,"Operation ID already used for a different request");
            return new AdjustmentResult(view(m),view(p),true);
        }
        if(!p.isActive())throw new ApiException(HttpStatus.CONFLICT,"Product is archived");
        if(a.delta()==0 || (a.kind()==Movement.Kind.SALE&&a.delta()>0) || (a.kind()==Movement.Kind.RESTOCK&&a.delta()<0))
            throw new ApiException(HttpStatus.BAD_REQUEST,"Sale removes stock; restock adds stock; correction must be nonzero");
        long next=(long)p.getStockQuantity()+a.delta();
        if(next<0||next>1000000)throw new ApiException(HttpStatus.CONFLICT,"Adjustment exceeds available stock or stock limit");
        var actor=accounts.findById(actorId).orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Account unavailable"));
        p.adjust(a.delta());products.flush();
        var m=movements.saveAndFlush(new Movement(a.operationId(),p,actor,a.delta(),a.kind(),a.reason().trim()));
        return new AdjustmentResult(view(m),view(p),false);
    }
    @Transactional(readOnly=true) public List<MovementView> history(int page,int size){
        return movements.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(0,page),Math.max(1,Math.min(size,100)))).stream().map(InventoryService::view).toList();
    }
    @Transactional(readOnly=true) public Dashboard dashboard(){
        var active=products.findAll().stream().filter(Product::isActive).toList();
        var low=active.stream().filter(p->p.getStockQuantity()<=p.getReorderLevel()).sorted(Comparator.comparingInt(Product::getStockQuantity)).toList();
        var value=active.stream().map(p->p.getPrice().multiply(BigDecimal.valueOf(p.getStockQuantity()))).reduce(BigDecimal.ZERO,BigDecimal::add);
        return new Dashboard(active.size(),active.stream().mapToLong(Product::getStockQuantity).sum(),low.size(),value,low.stream().limit(6).map(InventoryService::view).toList(),history(0,8));
    }
}
