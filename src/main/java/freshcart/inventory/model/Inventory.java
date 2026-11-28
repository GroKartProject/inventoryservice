package freshcart.inventory.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "inventory")
public class Inventory {

	// Shared key with Product Service's product_id - not auto-generated,
	// it is assigned when a dark-store inventory record is initialized
	// for an existing product.
	@Id
	@Column(name = "product_id")
	private Long productId;

	@Column(name = "available_quantity", nullable = false)
	private Integer availableQuantity;

	@Column(name = "last_updated", nullable = false)
	private LocalDateTime lastUpdated;

	public Long getProductId() {
		return productId;
	}

	public void setProductId(Long productId) {
		this.productId = productId;
	}

	public Integer getAvailableQuantity() {
		return availableQuantity;
	}

	public void setAvailableQuantity(Integer availableQuantity) {
		this.availableQuantity = availableQuantity;
	}

	public LocalDateTime getLastUpdated() {
		return lastUpdated;
	}

	public void setLastUpdated(LocalDateTime lastUpdated) {
		this.lastUpdated = lastUpdated;
	}
}
