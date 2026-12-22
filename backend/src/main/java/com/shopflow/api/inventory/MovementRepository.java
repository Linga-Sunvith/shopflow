package com.shopflow.api.inventory;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.Pageable;
public interface MovementRepository extends JpaRepository<Movement,UUID>{
    @EntityGraph(attributePaths={"product","actor"})
    List<Movement> findAllByOrderByCreatedAtDesc(Pageable page);
}
