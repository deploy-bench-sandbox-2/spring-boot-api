package dev.inventory;

import java.time.OffsetDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("items")
public record Item(@Id Long id, String sku, String name, int quantity, OffsetDateTime createdAt) {
}
