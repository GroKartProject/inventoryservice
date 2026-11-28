package freshcart.inventory.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import freshcart.inventory.model.Inventory;
import freshcart.inventory.service.InventoryService;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

	private final InventoryService inventoryService;

	public InventoryController(InventoryService inventoryService) {
		this.inventoryService = inventoryService;
	}

	// ADMIN only - initialize a dark-store record for a product
	@PostMapping
	public Object createInventory(@RequestBody Inventory inventory) {
		return inventoryService.createInventory(inventory);
	}

	@GetMapping
	public Object getAllInventory() {
		return inventoryService.getAllInventory();
	}

	@GetMapping("/{productId}")
	public Object getInventoryByProductId(@PathVariable Long productId) {
		return inventoryService.getInventoryByProductId(productId);
	}

	// ADMIN only - manual restock/adjustment
	@PutMapping("/{productId}")
	public Object updateInventory(@PathVariable Long productId, @RequestBody Inventory inventory) {
		return inventoryService.updateInventory(productId, inventory);
	}

	// Called by Order Service during checkout (Order -> Inventory).
	// Left open to any authenticated role since it fires as a side effect
	// of a normal customer order, not an admin action.
	@PostMapping("/{productId}/reserve")
	public Object reserve(@PathVariable Long productId, @RequestBody Map<String, Object> body) {
		Integer quantity = Integer.valueOf(body.get("quantity").toString());
		return inventoryService.reserve(productId, quantity);
	}

	// Called by Order Service when an order is cancelled (Order -> Inventory).
	@PostMapping("/{productId}/release")
	public Object release(@PathVariable Long productId, @RequestBody Map<String, Object> body) {
		Integer quantity = Integer.valueOf(body.get("quantity").toString());
		return inventoryService.release(productId, quantity);
	}
}
