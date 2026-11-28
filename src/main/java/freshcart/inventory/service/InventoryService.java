package freshcart.inventory.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import freshcart.inventory.client.NotificationClient;
import freshcart.inventory.model.Inventory;
import freshcart.inventory.repository.InventoryRepository;

@Service
public class InventoryService {

	private final InventoryRepository inventoryRepository;
	private final NotificationClient notificationClient;

	public InventoryService(InventoryRepository inventoryRepository, NotificationClient notificationClient) {
		this.inventoryRepository = inventoryRepository;
		this.notificationClient = notificationClient;
	}

	/** Initializes a dark-store inventory record for a product (ADMIN). */
	public Inventory createInventory(Inventory inventory) {
		inventory.setLastUpdated(LocalDateTime.now());
		return inventoryRepository.save(inventory);
	}

	public List<Inventory> getAllInventory() {
		return inventoryRepository.findAll();
	}

	// Called directly by staff AND by Order Service (Order -> Inventory)
	// to check available stock before/while placing an order.
	public Object getInventoryByProductId(Long productId) {
		return inventoryRepository.findById(productId).<Object>map(i -> i).orElseGet(() -> notFound(productId));
	}

	/** Manual restock/adjustment (ADMIN). */
	public Object updateInventory(Long productId, Inventory updated) {
		return inventoryRepository.findById(productId).<Object>map(existing -> {
			existing.setAvailableQuantity(updated.getAvailableQuantity());
			existing.setLastUpdated(LocalDateTime.now());
			Inventory saved = inventoryRepository.save(existing);
			// Notify StockRefillNotificationService that stock has been replenished
			notificationClient.triggerStockReplenished(productId, saved.getAvailableQuantity());
			return saved;
		}).orElseGet(() -> notFound(productId));
	}

	/**
	 * Decrements stock by `quantity` as part of order fulfillment
	 * (Order -> Inventory). Fails cleanly rather than going negative if
	 * there isn't enough available stock.
	 */
	public Object reserve(Long productId, Integer quantity) {
		var invOpt = inventoryRepository.findById(productId);
		if (invOpt.isEmpty()) {
			return notFound(productId);
		}

		Inventory inventory = invOpt.get();
		if (inventory.getAvailableQuantity() < quantity) {
			Map<String, Object> response = new HashMap<>();
			response.put("status", "error");
			response.put("message", "Insufficient stock for product " + productId
					+ " (available: " + inventory.getAvailableQuantity() + ", requested: " + quantity + ")");
			return response;
		}

		int remaining = inventory.getAvailableQuantity() - quantity;
		inventory.setAvailableQuantity(remaining);
		inventory.setLastUpdated(LocalDateTime.now());
		inventoryRepository.save(inventory);

		// If remaining stock hits low threshold (10 or below), automatically trigger refill alert
		if (remaining <= 10) {
			notificationClient.triggerLowStockAlert(productId, remaining, 10);
		}

		Map<String, Object> response = new HashMap<>();
		response.put("status", "success");
		response.put("inventory", inventory);
		return response;
	}

	/**
	 * Adds stock back, e.g. when an order is cancelled after inventory was
	 * already reserved (Order -> Inventory release).
	 */
	public Object release(Long productId, Integer quantity) {
		var invOpt = inventoryRepository.findById(productId);
		if (invOpt.isEmpty()) {
			return notFound(productId);
		}

		Inventory inventory = invOpt.get();
		inventory.setAvailableQuantity(inventory.getAvailableQuantity() + quantity);
		inventory.setLastUpdated(LocalDateTime.now());
		inventoryRepository.save(inventory);

		Map<String, Object> response = new HashMap<>();
		response.put("status", "success");
		response.put("inventory", inventory);
		return response;
	}

	private Map<String, Object> notFound(Long productId) {
		Map<String, Object> response = new HashMap<>();
		response.put("status", "error");
		response.put("message", "No inventory record for product " + productId);
		return response;
	}
}
