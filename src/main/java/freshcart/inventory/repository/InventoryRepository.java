package freshcart.inventory.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import freshcart.inventory.model.Inventory;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {
}
