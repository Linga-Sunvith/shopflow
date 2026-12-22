package com.shopflow.api.inventory;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1")
public class InventoryController {
    private final InventoryService service;
    public InventoryController(InventoryService service){this.service=service;}
    @GetMapping("/products") List<InventoryService.ProductView> products(){return service.list();}
    @PreAuthorize("hasRole('ADMIN')") @PostMapping("/products") @ResponseStatus(HttpStatus.CREATED)
    InventoryService.ProductView create(@Valid @RequestBody InventoryService.ProductInput input){return service.create(input);}
    @PreAuthorize("hasRole('ADMIN')") @PutMapping("/products/{id}") InventoryService.ProductView update(@PathVariable UUID id,@Valid @RequestBody InventoryService.ProductInput input){return service.update(id,input);}
    @PostMapping("/inventory/adjustments") InventoryService.AdjustmentResult adjust(@Valid @RequestBody InventoryService.Adjustment input,@AuthenticationPrincipal Jwt jwt){return service.adjust(input,UUID.fromString(jwt.getSubject()));}
    @GetMapping("/inventory/movements") List<InventoryService.MovementView> movements(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="30") int size){return service.history(page,size);}
    @PreAuthorize("hasRole('ADMIN')") @GetMapping("/dashboard") InventoryService.Dashboard dashboard(){return service.dashboard();}
}
